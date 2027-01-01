package org.novyx.batchsakshi

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import org.json.JSONArray
import java.util.Locale

enum class Screen { HOME, SCAN, TYPE, REVIEW, RESULT, VERIFY, LIBRARY, LOG, TRAINING, PAGE, INFO }
data class Event(val at:Long,val batch:String,val verdict:Verdict,val via:String,val ms:Long,val ref:String,val exercise:Boolean,val attempts:Int){
    fun encode()=JSONArray().put(at).put(batch).put(verdict.name).put(via).put(ms).put(ref).put(exercise).put(attempts)
    companion object{
        fun decode(a:JSONArray)=Event(a.getLong(0),a.getString(1),Verdict.valueOf(a.getString(2)),a.getString(3),a.getLong(4),a.getString(5),a.getBoolean(6),a.getInt(7))
    }
}
fun elapsed(ms:Long)=String.format(Locale.US,"%.1f s",ms/1000.0)
class Station(app:Application):AndroidViewModel(app){
    private val pref=app.getSharedPreferences("local", Context.MODE_PRIVATE)
    val reader=Reader()
    private val vault=Vault(app)
    var screen by mutableStateOf(Screen.HOME)
    var library by mutableStateOf<Library?>(null)
    var busy by mutableStateOf(false)
    var issue by mutableStateOf(false)
    var marathi by mutableStateOf(pref.getBoolean("mr",false))
    var rememberLog by mutableStateOf(pref.getBoolean("log",false))
    var history by mutableStateOf(runCatching{
        val a=JSONArray(pref.getString("checks","[]"));List(a.length()){Event.decode(a.getJSONArray(it))}
    }.getOrDefault(emptyList()))
    var exercise by mutableStateOf(false)
    var stale by mutableStateOf(false)
    var failed by mutableStateOf(pref.getBoolean("failed",false))
    var verifiedAt by mutableLongStateOf(pref.getLong("verifiedAt",0L))
    val policy get()=Policy(exercise,stale,failed,library!=null)
    var notice by mutableStateOf<Notice?>(null)
    var docId by mutableStateOf("")
    var pageNumber by mutableIntStateOf(1)
    var backPage=Screen.HOME
    var input by mutableStateOf("")
    var expiry by mutableStateOf("")
    var second by mutableStateOf("")
    var readings by mutableStateOf(listOf<String>())
    var raw by mutableStateOf("")
    var photo by mutableStateOf<Bitmap?>(null)
    var picked by mutableStateOf<Notice?>(null)
    var result by mutableStateOf(Decision(Verdict.UNKNOWN,emptyList()))
    var confirmed by mutableStateOf<Notice?>(null)
    var started by mutableLongStateOf(0L)
    var duration by mutableLongStateOf(0L)
    var via by mutableStateOf("")
    var attempts by mutableIntStateOf(0)
    var message by mutableStateOf("")
    var permissionDenied by mutableStateOf(false)
    private var recorded=0L
    init { manage("load") }
    fun tr(en:String,mr:String)=if(marathi)mr else en
    fun language(){marathi=!marathi;pref.edit().putBoolean("mr",marathi).apply()}
    fun manage(op:String,uri:Uri?=null){
        if(busy)return
        busy=true
        viewModelScope.launch {
            try{
                val l=withContext(Dispatchers.IO){
                    when(op){
                        "verify" -> vault.verify()
                        "import" -> requireNotNull(getApplication<Application>().contentResolver.openInputStream(requireNotNull(uri))).use{vault.install(it)}
                        "restore" -> vault.install()
                        else -> vault.load()
                    }
                }
                library=l;issue=false
                if(op!="load") {
                    if(op!="verify")failed=false
                    message=tr("All 10 files verified. Source dates are unchanged.","सर्व १० फाइल तपासल्या. मूळ तारखा बदललेल्या नाहीत.")
                }
                verifiedAt=System.currentTimeMillis()
            } catch(e:Exception){
                if(op=="verify" || library==null) {library=null;issue=true}
                failed=true
                message=tr("Check failed. Only verified files can be used.","तपासणी अयशस्वी. फक्त पडताळलेल्या फाइल वापरता येतील.")
            } finally{
                pref.edit().putBoolean("failed",failed).putLong("verifiedAt",verifiedAt).apply()
                busy=false
            }
        }
    }
    fun logs(on:Boolean){
        rememberLog=on
        pref.edit().putBoolean("log",on).apply()
        if(!on)clearHistory()
    }
    fun clearHistory(){history=emptyList();pref.edit().remove("checks").apply()}
    private fun log(){
        if(!rememberLog)return
        val top=confirmed?:result.hits.firstOrNull()?.notice
        val ref=top?.let{"${it.source} p.${it.page} #${it.serial}"}.orEmpty()
        val now=System.currentTimeMillis()
        val entry=Event(now,confirmed?.code?:input,result.verdict,via,duration,ref,exercise,attempts)
        history=(listOf(entry)+history.filterNot{it.at==recorded}).take(100)
        recorded=now
        pref.edit().putString("checks",JSONArray().also{a->history.forEach{a.put(it.encode())}}.toString()).apply()
    }
    fun csv()=buildString{
        appendLine("timestamp_ms,batch_text,verdict,method,elapsed_ms,evidence,practice,attempts")
        for(e in history)appendLine(listOf(e.at,"id:"+e.batch,e.verdict.label,e.via,e.ms,e.ref,e.exercise,e.attempts)
            .joinToString(","){"\""+it.toString().replace("\"","\"\"")+"\""})
    }
    private fun clear(){
        photo=null;raw="";readings=emptyList();input="";expiry="";second="";notice=null
        picked=null;confirmed=null;result=Decision(Verdict.UNKNOWN,emptyList());recorded=0L;duration=0L
        attempts=0;permissionDenied=false;via=""
    }
    fun go(s:Screen){
        if(busy)return
        clear()
        if(s==Screen.TRAINING)exercise=true
        if(s==Screen.HOME || s==Screen.LIBRARY || s==Screen.LOG){exercise=false;stale=false}
        screen=s
    }
    fun start(kind:String,retry:Boolean=false){
        if(busy || library==null)return
        if(!retry){clear();started=SystemClock.elapsedRealtime();via=kind}
        else if(!via.contains(kind))via+=" + $kind"
        attempts++
        permissionDenied=false
        screen=if(kind=="Camera")Screen.SCAN else Screen.TYPE
    }
    fun image(uri:Uri?=null,id:String?=null){
        if(busy || library==null)return
        start(id?:"Photo")
        screen=Screen.REVIEW
        viewModelScope.launch{
            busy=true
            try{
                val b=withContext(Dispatchers.IO){
                    if(uri!=null)reader.fromUri(getApplication(),uri)
                    else requireNotNull(getApplication<Application>().assets.open("training/$id.png").use{ BitmapFactory.decodeStream(it) })
                }
                captured(b,listOf(reader.bitmap(b)))
            }catch(e:Exception){if(e !is CancellationException){android.util.Log.w("BatchSakshi","Image unavailable - "+e.javaClass.simpleName);failure()}}finally{busy=false}
        }
    }
    fun failure(){
        screen=Screen.TYPE
        message=tr("Could not read the image. Type the printed batch.","फोटो वाचता आला नाही. बॅच क्रमांक टाइप करा.")
    }
    fun captured(b:Bitmap,scans:List<Reading>){
        photo=b;raw=scans.joinToString("\n\n"){it.text}
        val found=scans.flatMap{it.codes}.distinct()
        readings=(readings+found).distinct()
        input=found.firstOrNull().orEmpty()
        expiry=scans.firstOrNull{it.expiry.isNotBlank()}?.expiry.orEmpty()
        screen=Screen.REVIEW
    }
    fun check(extra:String="",choose:Notice?=null,agreed:Boolean=false){
        val db=library?:return
        input=Engine.printed(input)
        if(input.isBlank() && readings.isEmpty())return
        readings=(readings+input).filter{it.isNotBlank()}.distinct()
        result=Engine.decide(db.rows,readings,policy,extra,choose?.uid,agreed,expiry)
        confirmed=choose.takeIf{result.verdict==Verdict.MATCH}
        if(extra.isNotBlank()) readings=(readings+Engine.printed(extra)).distinct()
        duration=SystemClock.elapsedRealtime()-started
        second="";screen=Screen.RESULT;log()
    }
    fun verify(r:Notice?){picked=r;second="";screen=Screen.VERIFY}
    fun pdf(id:String,row:Notice?=null){
        backPage=screen;notice=row;docId=id;pageNumber=row?.page?:1;screen=Screen.PAGE
    }
    fun back(){
        if(busy)return
        when(screen){
            Screen.VERIFY->screen=Screen.RESULT
            Screen.PAGE->screen=backPage
            Screen.INFO,Screen.LIBRARY,Screen.LOG,Screen.TRAINING->go(Screen.HOME)
            Screen.HOME->Unit
            else ->go(if(exercise)Screen.TRAINING else Screen.HOME)
        }
    }
    override fun onCleared(){reader.close();super.onCleared()}
}