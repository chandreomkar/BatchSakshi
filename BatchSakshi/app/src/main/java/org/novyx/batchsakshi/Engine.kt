package org.novyx.batchsakshi

import java.text.Normalizer
import java.util.Locale

fun reportPeriod(id:String):String{
    val year=id.substringBefore("_").drop(3).ifEmpty{"2025"}
    return id.take(3).replaceFirstChar{it.uppercaseChar()}+"-"+year
}

data class Notice(val source:String, val serial:Int, val page:Int, val product:String, val maker:String,
    val expiry:String, val month:String, val raw:String, val reason:String, val url:String,
    val top:Float, val bottom:Float, val complete:Boolean, val code:String, val key:String, val portal:PortalInfo?=null) {
    val uid get()="$source-$serial-$code"
    val type get()=portal?.category ?: when(source.substringAfter("_")){
        "central" -> "Central NSQ"
        "state" -> "State NSQ"
        "revision" -> "Revised alert"
        else -> "Spurious"
    }
    val period get()=portal?.period ?: reportPeriod(source)
}
data class PortalInfo(val period:String,val category:String,val agency:String,val lab:String,
    val made:String,val remarks:String,val reply:String,val brand:String,val makerName:String)
enum class Verdict(val label:String){ MATCH("MATCH"), NEAR("NEAR MATCH"), ABSENT("NOT LISTED"), LOCAL("NOT LISTED HERE"), UNKNOWN("UNVERIFIED") }
enum class Why { EXACT, FORMAT, CONFUSION, ZERO, PARTIAL, ONE_EDIT }
data class Hit(val notice:Notice,val why:Why)
data class Reading(val codes:List<String>,val expiry:String="",val text:String="",val labelled:Boolean=false,val clipped:Boolean=false)
data class Decision(val verdict:Verdict,val hits:List<Hit>)
data class Policy(val exercise:Boolean=false,val overdue:Boolean=false,val failed:Boolean=false,val covered:Boolean=true,val indexed:Boolean=false) {
    // The installed collection is historical. Only a deliberately bounded exercise can issue absence.
    val ready get()=!overdue && !failed && covered
    val canExclude get()=exercise && ready
}
object Engine {
    private val separators=Regex("[^A-Z0-9]")
    private val allowed=Regex("[A-Z0-9]+(?:[./+_-][A-Z0-9]+)*")
    private val noise=Regex("[‐‑‒–—−]")
    fun printed(s:String)=Normalizer.normalize(s.trim(),Normalizer.Form.NFKC).uppercase(Locale.ROOT)
        .replace(noise,"-").replace(Regex("\\s+"),"")
    fun key(s:String)=printed(s).replace(separators,"")
    private fun fold(s:String)=s.replace('O','0').replace('I','1').replace('B','8')
    fun valid(s:String)=allowed.matches(printed(s)) && key(s).length in 2..32 && s.any{it.isDigit()}
    fun eligible(s:String)=valid(s) && key(s).length>=4 && !notBatch.matches(printed(s))
    fun month(raw:String):String {
        val t=raw.trim().uppercase(Locale.ROOT).trimEnd('.')
        val a=Regex("""^(0?[1-9]|1[012]|[A-Z]{3,9})[\s./-]*([0-9]{2}|[0-9]{4})$""").matchEntire(t)
            ?:return t.takeIf{Regex("""20\d\d-(0[1-9]|1[0-2])""").matches(it)}?:""
        val (m,y)=a.destructured
        val mn=m.toIntOrNull() ?: ("JAN FEB MAR APR MAY JUN JUL AUG SEP OCT NOV DEC".split(' ').indexOf(m.take(3))+1)
        return if(mn in 1..12) (if(y.length==2)"20$y" else y)+"-"+mn.toString().padStart(2,'0') else ""
    }
    private val exp=Regex("""(?im)\b(?:EXP(?:IRY|IRES)?|USE BEFORE)\.?\s*(?:DATE|DT)?[.\s:/-]*([A-Z]{3,9}[\s./-]*\d{2,4}|\d{1,2}[\s./-]+\d{2,4}|\d{4}-\d\d)\b""")
    // ML Kit can split "B. No.", a prefix, the hyphen and the digits into separate words.
    private val prefix=Regex("""\b(?:BATCH|BCH|LOT|B\s*[./-]?\s*N(?:O|0\b)?|BTCH|B\.)(?:\s*[./]?\s*(?:NUMBER|NO|N0\b|ID\b))?[\s.:#=/\-]*""")
    private val nextField=Regex("""\s+(?=(?:EXP(?:IRY|IRES)?|MFG|MFD|M[.]?R[.]?P|USE BEFORE|PKD|PRICE|LIC|BATCH|LOT|DATE|QTY|MKT|INCL|MFR|MANUF)\b)""")
    private val fallback=Regex("""(?<![A-Z0-9])[A-Z0-9][A-Z0-9_?./+-]{3,30}(?![A-Z0-9])""")
    private val notBatch=Regex("""(?:\d{1,2}[./-])?(?:0?[1-9]|1[012])[/.-](?:\d{2}|(?:19|20)\d\d)|(?:19|20)\d\d[-/](?:0[1-9]|1[012])|(?:JAN|FEB|MAR|APR|MAY|JUN|JUL|AUG|SEP|OCT|NOV|DEC)[-./]?\d{2,4}|\d+([./-]\d+)?(MG|ML|GM|MCG|KG|G|IU|%|TABLETS|TAB|CAPS)|\d+[.]\d{1,2}""")
    private val metadata=Regex("""\b(?:EXP(?:IRY|IRES)?|M\.?R\.?P|MFG|USE BEFORE|PRICE|MFD|PKD|LIC|LICENSE|GSTIN|PHONE|TEL|PIN|BARCODE|INR|RS|DATE)\b""")
    private val token=Regex("""^[A-Z0-9?][A-Z0-9?._/+-]{0,31}""")
    private fun likely(v:String)=v.any(Char::isDigit) && !notBatch.matches(v)
    private fun readLabel(tail:String):List<String> {
        val line=nextField.split(tail.lineSequence().first(),limit=2).first().trim()
            .replace(Regex("""\s*([-+/_])\s*"""),"$1")
        val parts=line.split(Regex("""\s+"""),limit=4)
        val a=token.find(parts[0])?.value?.trimEnd('.') ?: return emptyList()
        if(metadata.matches(a) || notBatch.matches(a))return emptyList()
        val b=parts.getOrNull(1)?.trimEnd('.',',').orEmpty()
        val c=parts.getOrNull(2)?.trimEnd('.',',').orEmpty()
        val letters=a.all(Char::isLetter) && a.length<=8
        if(letters && likely(b) && token.matches(b)){
            val suffix=if(c.length==1 && c[0].isLetterOrDigit())c else ""
            return listOf(a+b+suffix)
        }
        if(!likely(a))return emptyList()
        if(token.matches(b) && !metadata.matches(b) && !notBatch.matches(b) &&
            ((b.length==1 && b[0].isLetterOrDigit()) || (a.length<=4 && likely(b) && b.length<=5))) {
            return if(a.length>=4) listOf(a+b,a) else listOf(a+b)
        }
        return listOf(a)
    }
    fun parse(text:String):Reading{
        val u=Normalizer.normalize(text,Normalizer.Form.NFKC).uppercase(Locale.ROOT).replace(noise,"-")
        val expiry=exp.find(u)?.groupValues?.get(1).orEmpty()
        val explicit=prefix.findAll(u).flatMap{readLabel(u.substring(it.range.last+1))}
            .filter{it.length>=2}.distinct().take(8).toList()
        val guesses=if(explicit.isNotEmpty()) explicit else u.lines().flatMap{line->
            val left=metadata.find(line)?.let{line.take(it.range.first)}?:line
            fallback.findAll(left).map{it.value.trimEnd('.')}.filter{
                likely(it) && (it.any(Char::isLetter) || it.length in 5..12) &&
                !it.startsWith("EXP") && !it.startsWith("MFG") && !it.startsWith("MRP")
            }.toList()
        }.distinct().take(8)
        return Reading(guesses,expiry,text,explicit.isNotEmpty())
    }
    fun reliable(scans:List<Reading>):Boolean{
        val first=scans.firstOrNull()?.codes?.singleOrNull() ?: return false
        return eligible(first) && scans.all{it.labelled && !it.clipped && it.codes.singleOrNull()==first}
    }
    fun candidates(scans:List<Reading>):List<String>{
        val all=scans.flatMap{it.codes}.distinct()
        return all.sortedByDescending{code -> scans.sumOf { scan ->
            if(code !in scan.codes) 0L else if(scan.labelled) 3L else 1L
        }}
    }
    private fun reason(p:String,k:String,r:Notice):Why?{
        if(k.isEmpty())return null
        if(p==r.code)return Why.EXACT
        if(p.contains('?')){
            val mask=p.filter{it.isLetterOrDigit()||it=='?'}
            if(k.length>=3 && mask.length==r.key.length && mask.indices.all{mask[it]=='?' || mask[it]==r.key[it]})return Why.PARTIAL
            return null
        }
        if(k==r.key)return Why.FORMAT
        if(k.length>=4 && k.trimStart('0')==r.key.trimStart('0')) return Why.ZERO
        if(k.length>=4 && fold(k)==fold(r.key))return Why.CONFUSION
        if(k.length>=5 && r.key.startsWith(k) && r.key.length-k.length in 1..2) return Why.PARTIAL
        if(minOf(k.length,r.key.length)>=6 && kotlin.math.abs(k.length-r.key.length)==1){
            val longer=if(k.length>r.key.length) k else r.key
            val shorter=if(k.length>r.key.length) r.key else k
            val gap=longer.commonPrefixWith(shorter).length
            if(longer.removeRange(gap,gap+1)==shorter)return Why.ONE_EDIT
        }
        if(k.length>=7 && k.length==r.key.length && k.indices.count{k[it]!=r.key[it]}==1) return Why.ONE_EDIT
        return null
    }
    fun search(rows:List<Notice>,readings:List<String>):List<Hit>{
        val unique=readings.map(::printed).filter{it.isNotEmpty()}.distinct()
        // For each reading keep all exact and equivalent spellings. A generic
        // one-character neighbour is useful only if that reading has no direct hit.
        return unique.flatMap { input ->
            val k=input.replace(separators,"")
            val matches=rows.mapNotNull{r->reason(input,k,r)?.let{Hit(r,it)}}
            if(matches.any{it.why==Why.EXACT || it.why==Why.FORMAT})matches.filter{it.why!=Why.ONE_EDIT}
            else matches
        }.groupBy{it.notice.uid}.values.map{group->group.minBy{it.why.ordinal}}
            .sortedWith(compareBy<Hit>{it.why.ordinal}.thenBy{it.notice.source}.thenBy{it.notice.serial})
    }
    /** An explicit typed correction is another candidate. Earlier warnings remain in the result. */
    fun decide(rows:List<Notice>,inputs:List<String>,policy:Policy,second:String="",chosen:String?=null,
               identityChecked:Boolean=false,expiry:String="",localChecked:Boolean=false):Decision{
        val all=(inputs+second).map(::printed).filter{it.isNotBlank()}.distinct()
        val hits=search(rows,all)
        val selected=hits.find{it.notice.uid==chosen}?.notice
        val verified=selected!=null && selected.complete && identityChecked && printed(second)==selected.code &&
            (expiry.isBlank() || month(expiry)==selected.month)
        val primary=inputs.map(::printed).filter{it.isNotBlank()}.distinct()
        val local=eligible(primary.firstOrNull().orEmpty()) && primary.size==1 && localChecked && second.isBlank()
        val repeated=eligible(second) && printed(second) in primary
        val verdict=when {
            verified -> Verdict.MATCH
            hits.isNotEmpty() -> Verdict.NEAR
            policy.canExclude && inputs.isNotEmpty() && inputs.all{eligible(it) && printed(it)==printed(second)}
                && eligible(second) -> Verdict.ABSENT
            // This is a statement about the local index only, never a current regulatory status.
            !policy.exercise && policy.indexed && policy.ready && (local || repeated) -> Verdict.LOCAL
            else -> Verdict.UNKNOWN
        }
        return Decision(verdict,hits)
    }
}