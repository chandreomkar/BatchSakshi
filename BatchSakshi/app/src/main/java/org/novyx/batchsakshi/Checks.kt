package org.novyx.batchsakshi

import android.graphics.BitmapFactory
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable fun Input(m:Station)=with(m){
    val review=screen==Screen.REVIEW
    if(review){
        photo?.let{Image(it.asImageBitmap(),tr("Label","लेबल"),Modifier.fillMaxWidth().heightIn(max=200.dp).clip(Round).background(White))}
        Gap()
        Txt(tr("Read on this device","फोनने वाचलेला मजकूर"),19,Ink,Bold)
        if(readings.isEmpty())Hint(tr("No clear code. Enter it or retake the photo.","क्रमांक स्पष्ट नाही. टाइप करा किंवा पुन्हा फोटो घ्या."),true)
        else {
            Gap(6)
            if(clipped)Hint(tr("The number may be cut off. Centre the whole batch line or enter it manually.","क्रमांक कापला गेला असू शकतो. पूर्ण क्रमांक मध्यभागी घ्या किंवा हाताने लिहा."),true)
            else Txt(tr("Check each character against the pack.","पॅकवरील प्रत्येक अक्षर तपासा."),14,Grey)
            if(readings.size>1){
                Gap(8)
                Txt(tr("All readings will be searched.","सर्व क्रमांक तपासले जातील."),14,Gold,Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    readings.forEach{v->FilterChip(selected=input==v,onClick={input=v},label={Text(v)})}
                }
            }
        }
    }else{
        Txt(tr("Read the batch code","बॅच क्रमांक वाचा"),24,Ink,Bold);Gap(7)
        Txt(tr("Look for Batch, B.No. or LOT. Keep every zero and separator. Use ? for one unclear letter.","Batch, B.No. किंवा LOT शोधा. शून्य आणि चिन्हे तशीच ठेवा. अस्पष्ट अक्षरासाठी ? वापरा."),15,Grey)
    }
    Gap(16)
    Panel{
        Field(tr("Batch number","बॅच क्रमांक"),input,"e.g. IEW-1487B"){input=it.uppercase(Locale.ROOT)}
        Gap(11);Field(tr("Expiry (optional)","मुदत (ऐच्छिक)"),expiry,"MM/YYYY"){expiry=it}
        Gap(16)
        Action(tr("Check batch","बॅच तपासा"),Ic.Search,Engine.key(input).length>=2 && input.any{it.isDigit()}){check()}
        if(review){
            Gap(9);Action(tr("Scan again","पुन्हा स्कॅन करा"),Ic.PhotoCamera,alt=true){start("Camera",true)}
        }
    }
    Gap(12)
    if(review && raw.isNotEmpty()){
        var open by remember{mutableStateOf(false)}
        TextButton({open=!open}){Text(tr("Recognized text","वाचलेला मजकूर"));Glyph(if(open)Ic.ExpandLess else Ic.ExpandMore)}
        if(open)Panel{Txt(raw,14)}
    }
    if(!exercise)Hint(tr("Searches saved CDSCO reports through Nov 2026. No live check.","नोव्हेंबर २०२६ पर्यंतच्या जतन केलेल्या नोंदी तपासल्या जातील. थेट अपडेट नाही."),true)
}
fun Station.guidance(v:Verdict)=when(v){
    Verdict.MATCH->tr("The details you confirmed match a saved alert. Show the original notice to a pharmacist.","तुम्ही तपासलेले तपशील जतन केलेल्या सूचनेशी जुळतात. औषधतज्ज्ञांना मूळ सूचना दाखवा.")
    Verdict.NEAR->tr("A possible alert needs review. Check the product, maker and expiry on the pack.","संभाव्य सूचना सापडली. पॅकवरील औषध, उत्पादक आणि मुदत तपासा.")
    Verdict.ABSENT->tr("The rechecked code is absent from this practice list only. This cannot establish safety or authenticity.","पुन्हा तपासलेला क्रमांक फक्त या सराव यादीत नाही. यामुळे सुरक्षितता किंवा अस्सलपणा सिद्ध होत नाही.")
    Verdict.LOCAL->tr("No matching batch in the saved index. Newer or missing alerts may exist. This does not confirm safety or authenticity.","जतन केलेल्या यादीत ही बॅच सापडली नाही. नवीन सूचना असू शकतात. यामुळे सुरक्षितता किंवा अस्सलपणा सिद्ध होत नाही.")
    Verdict.UNKNOWN->when{
        failed->tr("Archive update failed. Check the original source before drawing a conclusion.","संग्रह अद्ययावत झाला नाही. मूळ सूचना तपासा.")
        !policy.ready->tr("The saved list is overdue or unavailable. Check current official notices.","जुनी यादी अपुरी आहे. नवीन अधिकृत सूचना तपासा.")
        !Engine.eligible(input)->tr("Part of this code is unclear. Enter the full batch number printed on the pack.","क्रमांक अपूर्ण आहे. पॅकवरील संपूर्ण बॅच क्रमांक टाइप करा.")
        readings.size>1->tr("Different codes were read. Type the printed batch again to check which one is correct.","वेगवेगळे क्रमांक वाचले. पॅकवरील बॅच पुन्हा लिहा.")
        else ->tr("Check the reading. Type the batch again from the pack to finish this search.","संभाव्य नोंद सापडली नाही. पॅक पाहून पुन्हा क्रमांक टाइप करा.")
    }
}
fun verdictColors(v:Verdict)=when(v){
    Verdict.MATCH->Fire to Rose
    Verdict.NEAR->Gold to Cream
    else ->Ink to Color(0xFFE5ECEF)
}
@Composable fun Speak(m:Station,words:String){
    val context=LocalContext.current
    var speech by remember{ mutableStateOf<TextToSpeech?>(null) }
    var ok by remember{mutableStateOf(false)}
    DisposableEffect(Unit){
        val engine=TextToSpeech(context){ok=it==TextToSpeech.SUCCESS}
        speech=engine
        onDispose{engine.stop();engine.shutdown()}
    }
    IconButton({
        val lang=if(m.marathi)Locale.forLanguageTag("mr-IN") else Locale.forLanguageTag("en-IN")
        val voice=speech?.voices?.filter{!it.isNetworkConnectionRequired && it.locale.language==lang.language}
            ?.maxByOrNull{if(it.locale.country=="IN")1 else 0}
        if(ok && voice!=null){
            speech?.voice=voice
            speech?.speak(words,TextToSpeech.QUEUE_FLUSH,null,"screening")
        }else m.message=m.tr("No offline voice installed for this language.","या भाषेसाठी ऑफलाइन आवाज उपलब्ध नाही.")
    }){Glyph(Icons.AutoMirrored.Rounded.VolumeUp,Ink,24,m.tr("Listen","ऐका"))}
}
@Composable fun Results(m:Station)=with(m){
    val v=result.verdict
    val (fg,bg)=verdictColors(v)
    val desc=if(v==Verdict.NEAR && result.hits.any{it.why==Why.EXACT})
        tr("The batch number is listed. Compare the product, maker and expiry before confirming a match.","बॅच क्रमांक यादीत आहे. पुष्टी करण्यापूर्वी औषध, उत्पादक आणि मुदत तपासा.")
        else guidance(v)
    val retry=v==Verdict.UNKNOWN && policy.ready
    val title=when{
        retry -> tr("CHECK CODE","क्रमांक तपासा")
        v==Verdict.LOCAL ->tr(v.label,"यादीत नाही")
        else ->v.label
    }
    Panel(bg,17){
        Row(verticalAlignment=Alignment.CenterVertically){
            Glyph(when(v){Verdict.MATCH->Ic.Report;Verdict.NEAR->Ic.WarningAmber;else->Ic.Info},fg,26)
            Space(9);Txt(title,if(v==Verdict.LOCAL)19 else 22,fg,FontWeight.ExtraBold,Modifier.weight(1f));Speak(m,desc)
        }
        Txt(desc,15,fg,FontWeight.Medium)
        Gap()
        Row(verticalAlignment=Alignment.CenterVertically){
            Txt(confirmed?.code?:searched,17,fg,Bold,Modifier.weight(1f),true)
            Glyph(Ic.Timer,fg,16);Space(5);Txt(elapsed(duration),14,fg,Bold)
        }
    }
    Gap(11)
    if(retry && (readings.size==1 || !exercise) && Engine.eligible(input)){
        Action(tr("Re-enter from label","पॅक पाहून पुन्हा लिहा"),Ic.Keyboard){verify(null)}
        Gap(12)
    }
    if(exercise)Txt(tr("Feb, May & Jun 2025  ·  9 local bulletins","फेब्रु., मे व जून २०२५  ·  ९ सूचना"),13,Grey,FontWeight.Medium)
    else {
        Txt(tr("$linkTotal batch links   ·   Through Nov 2026","$linkTotal बॅच संदर्भ   ·   नोव्हेंबर २०२६ पर्यंत"),14,Ink,Bold)
        Gap(3)
        Txt(tr("$pdfTotal PDFs and $tableTotal saved CDSCO tables. Coverage is incomplete.","$pdfTotal PDF आणि $tableTotal जतन केलेले तक्ते. सर्व सूचना उपलब्ध नाहीत."),13,Grey)
        if(v==Verdict.LOCAL){
            Gap(12)
            Hint(tr("Compare the number above with the pack. Check current notices with a pharmacist.","वरील क्रमांक पॅकशी जुळतो का ते पहा. नवीन सूचना औषधतज्ज्ञांसोबत तपासा."),true)
            Gap(10)
            PortalLink(m)
        }
    }
    if(!policy.canExclude && result.hits.isNotEmpty()){
        Gap(9); Hint(when{failed->tr("Update rejected. Earlier warnings retained.","फाइल नाकारली. जुन्या सूचना जतन केल्या.")
            stale->tr("Overdue check simulated. Known alerts stay visible.","जुन्या यादीचा सराव. आधीच्या सूचना दिसत राहतील.")
            else->tr("Offline snapshot. Check current notices with a pharmacist.","ऑफलाइन संग्रह. औषधतज्ज्ञांकडे नवीन सूचना तपासा.")},true)
    }
    val found=result.hits.sortedByDescending{it.notice.uid==confirmed?.uid}
    if(found.isNotEmpty()){
        Gap(17)
        val count=found.map{it.notice.source to it.notice.serial}.distinct().size
        Txt(tr("Source records ($count)","मूळ नोंदी ($count)"),18,Ink,Bold)
        if(found.size>1)Txt(tr("Compare all ${found.size} possible batch links.","सर्व ${found.size} संभाव्य नोंदी तपासा."),14,Grey)
        found.forEach{hit->Gap(10);RecordCard(this@with,hit)}
    }
    if(retry){
        Gap(10)
        Action(tr("Scan again","पुन्हा स्कॅन करा"),Ic.PhotoCamera,alt=true){start("Camera",true)}
    }
    Gap(15)
    Action(tr("New check","नवीन तपासणी"),Ic.CenterFocusStrong){back()}
    Gap(8)
    Action(tr("Correct or add a reading","क्रमांक दुरुस्त करा"),Ic.Edit,alt=true){
        start("Manual",true)
    }
    Gap()
    Txt(tr("Screening only. A notice alone does not establish a formal recall. No result proves safety, approval or absence of defects.","ही प्राथमिक तपासणी आहे. प्रत्येक सूचना म्हणजे औषध परत मागवण्याचा आदेश नाही. कोणताही निकाल सुरक्षितता, मंजुरी किंवा दोष नसल्याची खात्री देत नाही."),13,Grey)
}
@Composable fun RecordCard(m:Station,h:Hit)=with(m){
    val n=h.notice
    val chosen=n.uid==confirmed?.uid
    val related=library?.related(n)
    val why=when(h.why){
        Why.EXACT->tr("Exact code","क्रमांक जुळतो")
        Why.FORMAT->tr("Different punctuation","चिन्हे वेगळी")
        Why.CONFUSION->tr("Similar characters","सारखी अक्षरे")
        Why.ZERO->tr("Leading zero differs","सुरुवातीचे शून्य वेगळे")
        Why.PARTIAL->tr("Partial reading","अपूर्ण वाचन")
        Why.ONE_EDIT->tr("One character differs","एक अक्षर वेगळे")
    }
    Panel{
        Row(verticalAlignment=Alignment.CenterVertically){
            Txt(n.code,18,if(chosen)Fire else Ink,Bold,Modifier.weight(1f),true)
            Txt(if(chosen)tr("Confirmed","पुष्टी केली") else why,12,if(chosen)Fire else Gold,Bold)
        }
        Gap(7);Txt(n.product,16,Ink,Bold)
        if(related!=null){
            Gap(7);Txt(tr("Related alert or revision. Check the PDF before relying on the listed maker.","संबंधित सूचना किंवा दुरुस्ती आहे. उत्पादकासाठी मूळ PDF तपासा."),14,Fire,Bold)
        }
        Gap(7);Txt(n.maker.ifBlank{tr("Maker unknown","उत्पादक उपलब्ध नाही")},13,Grey)
        Gap(6);Txt(tr("Expiry  ","मुदत  ")+n.expiry.ifBlank{"—"},14,Ink,Bold)
        if(n.reason.isNotBlank()){Gap(6);Txt(n.reason,14,Fire,FontWeight.Medium)}
        Gap(12);HorizontalDivider(color=Line);Gap(11)
        Txt(n.type+" · "+n.period,14,Ink,Bold)
        if(n.portal!=null)Txt(n.portal.lab,13,Grey)
        else Txt(tr("Page ${n.page}   /   Row ${n.serial}","पान ${n.page}   /   नोंद ${n.serial}"),13,Grey)
        if(!n.complete) {Gap(7);Txt(tr("This record needs further review. Keep the warning open.","माहिती अपुरी आहे. सूचना लक्षात ठेवा."),13,Gold,Bold)}
        if(expiry.isNotBlank() && n.month!="" && Engine.month(expiry)!=n.month){
            Gap(6);Txt(tr("Expiry differs or could not be read. Recheck it.","मुदत जुळत नाही. पुन्हा तपासा."),14,Fire,Bold)
        }
        Gap(12)
        if(n.portal==null)Action(tr("Open original PDF","मूळ PDF उघडा"),Ic.PictureAsPdf,alt=true){pdf(n.source,n)}
        else Action(tr("View saved record","जतन केलेली नोंद पहा"),Ic.Description,alt=true){pdf(n.source,n)}
        if(related!=null){
            Gap(8)
            Action(tr("Open related PDF","संबंधित PDF उघडा"),Ic.PictureAsPdf,alt=true){pdf(related.source,related)}
        }
        if(n.complete && confirmed==null){
            Gap(8)
            Action(tr("Compare with pack","पॅकशी तुलना करा"),Icons.AutoMirrored.Rounded.FactCheck){verify(n)}
        }
    }
}
@Composable fun Verify(m:Station)=with(m){
    val n=picked
    Txt(tr("Read the pack again","पॅक पुन्हा वाचा"),23,Ink,Bold)
    Gap(8)
    Txt(tr("Enter the full printed code independently, including leading zeros.","सुरुवातीच्या शून्यांसह संपूर्ण छापील क्रमांक पुन्हा लिहा."),15,Grey)
    Gap(14)
    photo?.let{Image(it.asImageBitmap(),tr("Original label","मूळ लेबल"),Modifier.fillMaxWidth().heightIn(max=168.dp).clip(Round).background(White)); Gap(8)}
    Field(tr("Re-enter batch","बॅच पुन्हा लिहा"),second){second=it.uppercase(Locale.ROOT)}
    val checks=remember{mutableStateListOf(false,false,false)}
    if(n!=null){
        Gap()
        Panel{
            Txt(tr("Tick only matching details","जुळणारे तपशीलच निवडा"),16,Ink,Bold)
            val labels=listOf(n.product,n.maker,tr("Expiry  ","मुदत  ")+n.expiry)
            labels.forEachIndexed{i,t->
                Row(Modifier.fillMaxWidth().clickable{checks[i]=!checks[i]}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                    Checkbox(checks[i],{checks[i]=it});Txt(t,14,Ink,FontWeight.Medium)
                }
            }
            if(expiry.isNotBlank() && Engine.month(expiry)!=n.month){
                Gap();Hint(tr("Expiry conflict. The warning will remain unresolved.","मुदत जुळत नाही. सूचना कायम राहील."),true)
            }
        }
    }else{
        Gap();Hint(tr("A different reading will trigger another search. An unresolved code cannot be cleared.","क्रमांक बदलल्यास पुन्हा शोध घेतला जाईल. अस्पष्ट क्रमांकाला अंतिम निकाल मिळणार नाही."))
    }
    Gap(16)
    Action(tr("Confirm and check","पुष्टी करून तपासा"),Ic.Search,Engine.valid(second) && (n==null || checks.all{it})){
        check(second,n,checks.all{it})
    }
    Gap(9);Action(tr("Keep unresolved","पुष्टी करू नका"),alt=true){back()}
}
@Composable fun Practice(m:Station)=with(m){
    Txt(tr("Read a training label","सरावासाठी लेबल वाचा"),23,Ink,Bold)
    Gap(8)
    Txt(tr("These ten images run through the same OCR as the camera. Four codes are invented. Use mock packs only.","या दहा प्रतिमा कॅमेऱ्यासारख्याच पद्धतीने वाचल्या जातात. चार क्रमांक काल्पनिक आहेत. फक्त सरावासाठी वापरा."),14,Grey)
    Gap()
    Panel{
        Row(verticalAlignment=Alignment.CenterVertically){
            Txt(tr("Simulate overdue list","जुन्या यादीचा सराव"),15,Ink,Bold,Modifier.weight(1f))
            Switch(stale,{stale=it})
        }
        Txt(if(failed)tr("Import failed. Restore the archive first.","संग्रह पुन्हा जोडा.")
            else if(stale)tr("Day 8. New negatives blocked.","आठवा दिवस. नकारात्मक निकाल बंद.")
            else tr("Closed exercise. Only these nine files count.","मर्यादित सराव. फक्त या नऊ फाइल तपासल्या जातील."),13,Grey)
        Gap(10)
        Action(tr("Scan a practice pack","सराव पॅक स्कॅन करा"),Ic.PhotoCamera){start("Camera")}
        Gap(8)
        Action(tr("Type a practice code","सराव क्रमांक लिहा"),Ic.Keyboard,alt=true){start("Manual")}
    }
    Gap(18)
    Txt(tr("Five-pack rehearsal","पाच पॅकचा सराव"),17,Ink,Bold)
    Gap(4)
    Txt("A01  ·  A03  ·  A02  ·  A05  ·  A08",14,Teal,Bold)
    Gap(10)
    val assets=LocalContext.current.assets
    for(i in 1..10 step 2){
        Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){
            for(j in i..i+1){
                val id="A"+j.toString().padStart(2,'0')
                val img=remember(id){assets.open("training/$id.png").use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=4})!!}}
                Panel(White,10,Modifier.weight(1f).clip(Round).clickable{image(id=id)}){
                    Image(img.asImageBitmap(),null,Modifier.fillMaxWidth().aspectRatio(1.88f))
                    Row(verticalAlignment=Alignment.CenterVertically){Txt(id,15,Teal,Bold,Modifier.weight(1f));Glyph(Ic.DocumentScanner,Teal,19)}
                }
            }
        }
        Gap(10)
    }
    Txt(tr("For A07, the last letter is hidden. Inspect both B and C. This exercise cannot establish accuracy on real packaging.","A07 चे शेवटचे अक्षर लपवले आहे. B आणि C तपासा. हा सराव प्रत्यक्ष पॅकवरील अचूकता सिद्ध करत नाही."),14,Grey)
}