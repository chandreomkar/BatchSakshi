package org.novyx.batchsakshi

import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.Settings
import androidx.test.platform.app.InstrumentationRegistry
import java.io.*
import java.util.zip.*
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class OfflineTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private fun testVault()=Vault(context,File(context.cacheDir,"test-"+System.nanoTime()))
    private val exercise=Policy(exercise=true)
    @Test fun filesAndRows(){
        val v=testVault()
        val l=v.load()
        assertEquals(9,l.sources.size)
        assertEquals(480,l.rows.size)
        for(doc in l.sources){
            ParcelFileDescriptor.open(l.pdf(doc.id),ParcelFileDescriptor.MODE_READ_ONLY).use{ fd->
                PdfRenderer(fd).use{pdf->
                    assertEquals(doc.pages,pdf.pageCount)
                    for(n in l.rows.filter{it.source==doc.id}){
                        assertTrue(n.page in 1..pdf.pageCount)
                        assertTrue(n.bottom>n.top && n.bottom<=1 && n.top>=0)
                        assertEquals(n.key,Engine.key(n.code))
                    }
                }
            }
        }
        val hit=l.rows.single{it.code=="05240198"}
        assertFalse(hit.complete)
        assertTrue(l.rows.none{it.code=="5240198"})
        assertEquals(5,l.rows.filter{it.code=="TST2301"}.map{it.product}.distinct().size)
        assertEquals(setOf("IEW1480C","IEW-1480B"),l.rows.filter{it.serial==25 && it.source=="jun_central"}.map{it.code}.toSet())
        for((code,exp) in mapOf("LGN05/186/08" to "2026-04","AT24034149" to "2026-02","DFP-2403" to "2025-12")){
            assertEquals(exp,l.rows.single{it.code==code}.month)
        }
    }
    @Test fun portalScope(){
        val l=testVault().load()
        assertEquals(7600,l.allRows.size)
        assertEquals(7118,l.portalRows.size)
        val normal=Policy(indexed=true)
        fun lookup(value:String)=Engine.decide(l.allRows,listOf(value),normal,localChecked=true)
        val saved=lookup("PSV-02/26")
        assertEquals(Verdict.NEAR,saved.verdict)
        assertEquals("Nov-2026",saved.hits.first().notice.period)
        assertTrue(saved.hits.first().notice.complete)
        assertTrue(l.rows.none{it.code=="PSV-02/26"})
        assertFalse(lookup("1630T092").hits.first().notice.complete)
        assertEquals(Verdict.LOCAL,lookup("26861295").verdict)
        assertEquals(5,lookup("TST2301").hits.count{it.why==Why.EXACT})
        assertEquals(Verdict.NEAR,lookup("5240198").verdict)
        assertTrue(l.portalRows.any{it.code=="03BF2260" && it.raw.startsWith("03BF226")})
        assertTrue(l.portalRows.all{it.portal!=null && it.key==Engine.key(it.code)})
    }
    @Test fun historyAndRevisions(){
        val v=testVault()
        val archive=v.load()
        assertEquals(107,archive.tableCount)
        assertEquals(7281,archive.allRows.map{it.code}.toSet().size)
        assertEquals(7600,archive.allRows.map{it.uid}.toSet().size)
        assertEquals(118,archive.allRows.count{it.code.startsWith("0")})
        assertEquals(42,archive.missingCodes)
        assertEquals(480,archive.rows.size)
        fun find(code:String)=Engine.search(archive.allRows,listOf(code)).filter{it.why==Why.EXACT}.map{it.notice}
        assertTrue(find("21702S1117").any{it.period=="Jan-2019"})
        assertTrue(find("17B24005").any{it.period=="Dec-2024"})
        assertEquals(1,find("DL5872").count{it.period=="Apr-2020"})
        assertEquals(2,find("BHCJ-009").count{it.period=="Apr-2024"})
        for(code in listOf("AB301008C","WM21E005","OL0492","GN2064","AS-9057")){
            assertTrue(find(code).any{!it.complete})
        }
        val corrected=find("4F30009").single{it.period=="Nov-2024"}
        assertFalse(corrected.complete)
        assertEquals("nov2024_revision",archive.related(corrected)?.source)
        assertEquals(40,archive.related(corrected)?.serial)
        assertTrue(find("5240226").any{it.source=="mar2025_spurious" && !it.complete})
        assertTrue(find("05240226").any{it.source.startsWith("may_")})
        assertTrue(archive.rows.none{it.code=="G303123"})
        assertTrue(find("G303123").any{it.source=="apr2025_spurious" && !it.complete})
        assertEquals(21,archive.extra.references.size)
        assertEquals(18,archive.documents.size)
        for(doc in archive.extra.documents){
            ParcelFileDescriptor.open(archive.pdf(doc.id),ParcelFileDescriptor.MODE_READ_ONLY).use{fd->
                PdfRenderer(fd).use{pdf->assertEquals(doc.pages,pdf.pageCount)}
            }
        }
        val damaged=archive.pdf("mar2025_spurious")
        damaged.writeText("test damaged cache")
        assertEquals(7600,v.load().allRows.size)
        assertTrue(damaged.length()>100000)
    }
    @Test fun galleryDecode(){
        val file=File(context.cacheDir,"test-label.png")
        context.assets.open("training/A04.png").use{input->file.outputStream().use{input.copyTo(it)}}
        val reader=Reader()
        try{
            val b=reader.fromUri(context,android.net.Uri.fromFile(file))
            assertTrue(b.width>0 && b.height>0)
            val seen=runBlocking{reader.bitmap(b)}
            assertTrue("TST2301" in seen.codes)
        } finally{reader.close();file.delete()}
    }
    @Test fun rejectDamagedZip(){
        val v=testVault()
        val original=v.load()
        fun zip(damaged:Boolean):InputStream{
            val bytes=ByteArrayOutputStream()
            ZipOutputStream(bytes).use{out->
                for(file in original.folder.listFiles().orEmpty().filter{it.extension in setOf("sqlite","pdf")}){
                    out.putNextEntry(ZipEntry(file.name))
                    if(damaged && file.extension=="sqlite")out.write(42) else file.inputStream().use{it.copyTo(out)}
                    out.closeEntry()
                }
            }
            return bytes.toByteArray().inputStream()
        }
        assertTrue(runCatching{v.install(zip(true))}.isFailure)
        assertEquals(original.folder,v.verify().folder)
        assertEquals(480,v.load().rows.size)
        assertNotEquals(original.folder,v.install(zip(false)).folder)
        assertEquals(480,v.verify().rows.size)
    }
    @Test fun readTenPracticeImages()=runBlocking {
        val vault=testVault().load()
        val reader=Reader()
        val answers=listOf("IEW-1487B","1-7831","EZF-2107","TST2301","IEW1672C","1-3098","IEW-1487?","EZF-3046","IEW1480C","IEW-1602B")
        val trials=JSONArray()
        val report=JSONObject().put("airplaneMode",Settings.Global.getInt(context.contentResolver,Settings.Global.AIRPLANE_MODE_ON,0)==1)
            .put("device",android.os.Build.MODEL).put("api",android.os.Build.VERSION.SDK_INT).put("trials",trials)
        try{
            for((i,answer) in answers.withIndex()){
                val id="A"+(i+1).toString().padStart(2,'0')
                val b=context.assets.open("training/$id.png").use{BitmapFactory.decodeStream(it)}
                val started=SystemClock.elapsedRealtime()
                val seen=reader.bitmap(requireNotNull(b))
                val ms=SystemClock.elapsedRealtime()-started
                val pre=Engine.decide(vault.rows,seen.codes,exercise)
                trials.put(JSONObject().put("task",id).put("expectedText",answer).put("codes",JSONArray(seen.codes))
                    .put("containsExpected",answer in seen.codes).put("expiry",seen.expiry)
                    .put("firstVerdict",pre.verdict.label).put("rows",JSONArray(pre.hits.map{it.notice.uid}))
                    .put("ocrOnlyMs",ms)
                    .put("outcomeWithScriptedConfirmation",when(i+1){
                        4,7 -> pre.verdict.label
                        else -> Engine.decide(vault.rows,seen.codes,exercise,answer,
                            pre.hits.firstOrNull{it.notice.code==answer}?.notice?.uid,true,seen.expiry).verdict.label
                    }))
            }
            context.filesDir.resolve("practice-report.json").writeText(report.toString(2))
            assertEquals(10,trials.length())
        }finally{reader.close()}
    }
}