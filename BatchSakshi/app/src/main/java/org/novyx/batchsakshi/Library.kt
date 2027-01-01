package org.novyx.batchsakshi

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*

fun stamp(ms:Long)=SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.ENGLISH).format(Date(ms))

@Composable fun Notices(m:Station)=with(m){
    val archive=library?:return@with
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){u->if(u!=null)manage("import",u)}
    var q by remember{mutableStateOf("")}
    Txt(tr("Saved notices","जतन केलेल्या सूचना"),25,Ink,Bold)
    Gap(7)
    Txt(tr("$pdfTotal PDFs + $tableTotal tables   •   $linkTotal batch links","$pdfTotal PDF + $tableTotal तक्ते   •   $linkTotal बॅच संदर्भ"),14,Grey)
    Gap(13)
    OutlinedTextField(q,{q=it.take(50)},leadingIcon={Glyph(Ic.Search)},modifier=Modifier.fillMaxWidth(),singleLine=true,
        placeholder={Text(tr("Product, maker or batch","औषध, उत्पादक किंवा बॅच"))},shape=Small,
        colors=OutlinedTextFieldDefaults.colors(unfocusedContainerColor=White,unfocusedBorderColor=Line,focusedContainerColor=White))
    Gap()
    if(q.isNotBlank()){
        val query=q.trim()
        val key=Engine.key(query)
        val found=archive.allRows.filter{n->listOf(n.product,n.maker,n.code,n.key,n.portal?.brand.orEmpty()).any{it.contains(query,true)}
            || (key.isNotBlank() && n.key.contains(key))}.sortedByDescending{it.key==key}.take(50)
        Txt(tr("Matching links · up to 50 shown","जुळणारे संदर्भ · जास्तीत जास्त ५०"),14,Grey)
        if(found.isEmpty())Hint(tr("No search result. Use the batch checker to review variations.","नोंद सापडली नाही. इतर शक्यता तपासण्यासाठी बॅच तपासा."),true)
        found.forEach{n->LineItem(Ic.Description,n.code+" · "+n.period,n.product){pdf(n.source,n)}}
    }else{
        Panel{
            Txt(tr("Offline archive","ऑफलाइन संग्रह"),17,Ink,Bold)
            Gap(5);Txt(tr("Latest reporting month • Nov 2026","शेवटचा महिना • नोव्हेंबर २०२६"),14,Grey)
            Txt(tr("Local file check • ","फोनवरील फाइल तपासणी • ")+stamp(verifiedAt),13,Grey)
            Gap(12);Hint(if(failed)tr("Rejected import. Last valid files retained.","नवीन फाइल नाकारली. आधीच्या फाइल जतन केल्या.")
                else tr("No live sync. A file check verifies integrity only. Newer alerts may exist.","थेट अपडेट नाही. फक्त फाइल तपासली आहे. नवीन सूचना असू शकतात."),true)
            Gap(12);Action(tr("Verify local files","फाइल तपासा"),Ic.VerifiedUser,alt=true){manage("verify")}
        }
        Gap(12)
        Txt(tr("Search above to find batch records from Jan 2019 to Nov 2026. Selected reports only.","जानेवारी २०१९ ते नोव्हेंबर २०२६ या काळातील निवडक नोंदी वर शोधा."),14,Grey)
        Gap(10);PortalLink(m)
        Gap(18);Txt(tr("Original CDSCO PDFs","मूळ CDSCO PDF"),17,Ink,Bold)
        archive.documents.sortedByDescending{it.id.substringBefore("_").drop(3).ifEmpty{"2025"}+("janfebmaraprmayjunjulaugsepoctnovdec".indexOf(it.id.take(3))).toString().padStart(2,'0')}.forEach{d->
            LineItem(Ic.PictureAsPdf,d.title,tr("${d.count} entries   ·   ${d.pages} pages","${d.count} नोंदी   ·   ${d.pages} पाने")){pdf(d.id)}
            HorizontalDivider(color=Line)
        }
        Gap(16);Txt(tr("Restore this release","मूळ संग्रह पुन्हा जोडा"),17,Ink,Bold)
        Gap(6);Txt(tr("Import a matching NovYX PDF archive backup. Additional bulletins and tables stay bundled with the app. Unknown releases and changed files are rejected. This cannot refresh source dates.","याच आवृत्तीची NovYX ZIP निवडा. बदललेल्या फाइल नाकारल्या जातील. मूळ तारखा बदलणार नाहीत."),14,Grey)
        Gap();Action(tr("Import backup","बॅकअप निवडा"),Ic.FileOpen,alt=true){pick.launch(arrayOf("application/zip","application/x-zip-compressed"))}
        Gap(8);Action(tr("Restore bundled copy","मूळ प्रत परत मिळवा"),Ic.Restore,alt=true){manage("restore")}
    }
}
@Composable fun PortalLink(m:Station){
    val ctx=LocalContext.current
    Action(m.tr("Open CDSCO online","CDSCO संकेतस्थळ उघडा"),Ic.Language,alt=true){
        runCatching{
            val uri=android.net.Uri.parse("https://cdscoonline.gov.in/CDSCO/viewPublicNSQDrug")
            ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,uri))
        }.onFailure{m.message=m.tr("Open the CDSCO portal in a browser.","ब्राउझरमध्ये CDSCO संकेतस्थळ उघडा.")}
    }
}
@Composable private fun PortalPage(m:Station,n:Notice)=with(m){
    val info=requireNotNull(n.portal)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)){
        Txt(tr("Saved CDSCO record","जतन केलेली CDSCO नोंद"),22,Ink,Bold)
        Gap(6)
        Txt(n.type+"   ·   "+info.period,15,Teal,Bold)
        library?.related(n)?.let{rel->
            Gap()
            Hint(tr("Related PDF or revision available. Check it for changes to the original report.","संबंधित PDF किंवा दुरुस्ती पहा. मूळ नोंदीत बदल असू शकतो."),true)
            Gap()
            Action(tr("Open related PDF","संबंधित PDF उघडा"),Ic.PictureAsPdf,alt=true){
                notice=rel;docId=rel.source;pageNumber=rel.page
            }
        }
        Gap()
        Panel{
            val fields=listOf(
                tr("Batch as published","मूळ बॅच क्रमांक") to n.raw,
                tr("Product","औषध") to n.product,
                tr("Brand","ब्रँड") to info.brand.takeUnless{it=="NA"}.orEmpty(),
                tr("Manufacturer name","उत्पादकाचे नाव") to info.makerName,
                tr("Manufactured by","उत्पादक") to n.maker,
                tr("Manufactured","निर्मिती") to info.made,
                tr("Expiry","मुदत") to n.expiry,
                tr("Reported finding","नोंदवलेला निष्कर्ष") to n.reason,
                tr("Remarks","शेरा") to info.remarks,
                tr("Firm reply","कंपनीचे उत्तर") to info.reply,
                tr("Reporting source","नोंद करणारी संस्था") to listOf(info.agency,info.lab).filter{it.isNotBlank()}.joinToString(" / ")
            )
            for((name,value) in fields)if(value.isNotBlank()){
                Txt(name,13,Grey);Txt(value,15,Ink,Bold);Gap(9)
            }
        }
        Gap()
        Hint(tr("Saved table row ${n.serial}. To check online, select ${info.period} and All reporting sources on the CDSCO portal. No batch code is sent.","जतन केलेली नोंद ${n.serial}. CDSCO वर ${info.period} आणि सर्व स्रोत निवडा. बॅच क्रमांक पाठवला जात नाही."))
        Gap()
        PortalLink(m)
    }
}
@Composable fun EvidencePage(m:Station)=with(m){
    val selected=notice
    if(selected?.portal!=null){PortalPage(m,selected);return@with}
    val archive=library?:return@with
    val doc=archive.documents.first{it.id==docId}
    var zoom by remember {mutableFloatStateOf(1f)}
    var bitmap by remember{mutableStateOf<Bitmap?>(null)}
    var failedPage by remember{mutableStateOf(false)}
    val p=pageNumber
    val marker=notice?.takeIf{it.page==p}
    LaunchedEffect(p){
        bitmap=null;failedPage=false;zoom=if(marker!=null)2.5f else 1f
        try{
            val file=archive.pdf(doc.id)
            bitmap=withContext(Dispatchers.IO){
                ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY).use{fd->
                    PdfRenderer(fd).use{pdf->pdf.openPage(p-1).use{pg->
                        val scale=2620f/maxOf(pg.width,pg.height)
                        val bm=Bitmap.createBitmap((pg.width*scale).toInt(),(pg.height*scale).toInt(),Bitmap.Config.ARGB_8888)
                        bm.eraseColor(android.graphics.Color.WHITE)
                        pg.render(bm,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        if(marker!=null && marker.bottom>marker.top){
                            Canvas(bm).drawRect(0f,bm.height*marker.top,bm.width.toFloat(),bm.height*marker.bottom,
                                android.graphics.Paint().apply{color=0x55FFCD34})
                        }
                        bm
                    }}
                }
            }
        }catch(e:Exception){if(e !is CancellationException)failedPage=true}
    }
    Column(Modifier.fillMaxSize().padding(horizontal=14.dp)){
        Txt(doc.title,18,Ink,Bold)
        Gap(5)
        Txt(if(marker!=null)tr("Highlighted row ${marker.serial}  ·  ${marker.code}","ठळक नोंद ${marker.serial}  ·  ${marker.code}")
            else tr("CDSCO  ·  Saved PDF","CDSCO  ·  जतन केलेली PDF"),14,Teal,Bold)
        Gap(8)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clip(Small).background(Line),contentAlignment=Alignment.Center){
            val w=maxWidth
            val b=bitmap
            if(b==null){if(failedPage)Txt(tr("PDF unavailable","PDF उपलब्ध नाही")) else CircularProgressIndicator()}
            else key(p){
                val y=rememberScrollState();val x=rememberScrollState()
                LaunchedEffect(zoom,b){
                    delay(70)
                    val mid=if(marker!=null)(marker.top+marker.bottom)/2 else 0f
                    y.scrollTo(((y.maxValue+y.viewportSize)*mid-y.viewportSize/2f).toInt().coerceIn(0,y.maxValue))
                }
                Box(Modifier.verticalScroll(y).horizontalScroll(x)){
                    Image(b.asImageBitmap(),tr("CDSCO page $p","CDSCO पान $p"),Modifier.width(w*zoom).aspectRatio(b.width.toFloat()/b.height))
                }
            }
        }
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
            IconButton({pageNumber--},enabled=p>1){Glyph(Icons.AutoMirrored.Rounded.ArrowBack,if(p>1)Teal else Grey,22,tr("Previous page","मागील पान"))}
            Txt("$p / ${doc.pages}",15,Ink,Bold)
            IconButton({pageNumber++},enabled=p<doc.pages){Glyph(Icons.AutoMirrored.Rounded.ArrowForward,Teal,22,tr("Next page","पुढील पान"))}
            IconButton({zoom=(zoom-0.75f).coerceAtLeast(1f)}){Glyph(Ic.ZoomOut,Teal,25,tr("Zoom out","लहान करा"))}
            Txt("${(zoom*100).toInt()}%",14,Grey)
            IconButton({zoom=(zoom+0.75f).coerceAtMost(4f)}){Glyph(Ic.ZoomIn,Teal,25,tr("Zoom in","मोठे करा"))}
        }
        Txt(tr("Published ","प्रसिद्धी ")+doc.posted+"  ·  cdsco.gov.in",12,Grey)
        Gap()
    }
}
@Composable fun History(m:Station)=with(m){
    val ctx=LocalContext.current
    var confirm by remember{mutableStateOf(false)}
    var disable by remember{mutableStateOf(false)}
    val save=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){u->
        if(u!=null)runCatching{requireNotNull(ctx.contentResolver.openOutputStream(u)).bufferedWriter().use{it.write(csv())}}
            .onSuccess{message=tr("CSV exported","CSV जतन केली")}.onFailure{message=tr("Export failed","CSV जतन झाली नाही")}
    }
    Txt(tr("Check history","तपासणी इतिहास"),25,Ink,Bold);Gap()
    Panel{
        Row(verticalAlignment=Alignment.CenterVertically){
            Txt(tr("Save on this phone","या फोनवर जतन करा"),17,Ink,Bold,Modifier.weight(1f))
            Switch(rememberLog,{if(it)logs(true) else{disable=true;confirm=true}})
        }
        Txt(tr("Off by default. Stores the last 100 checks, times and references. No photos or patient details.","शेवटच्या १०० तपासण्या, वेळ आणि संदर्भ जतन होतात. फोटो किंवा रुग्णांची माहिती जतन होत नाही."),14,Grey)
    }
    Gap()
    if(history.isEmpty()){
        Gap(24);BoxIcon(Ic.History,Teal,Soft,56);Gap()
        Txt(tr("No saved checks","नोंदी उपलब्ध नाहीत"),19,Ink,Bold)
        Txt(tr("Enable history before starting a timed rehearsal.","वेळ मोजण्यासाठी सरावापूर्वी इतिहास चालू करा."),14,Grey)
    }else{
        Action(tr("Export CSV","CSV जतन करा"),Ic.FileDownload,alt=true){save.launch("BatchSakshi-checks.csv")}
        TextButton({disable=false;confirm=true}){Txt(tr("Clear history","इतिहास हटवा"),15,Fire,Bold)}
        history.forEach{e->
            Panel{
                Row(verticalAlignment=Alignment.CenterVertically){
                    Txt(e.batch,17,Ink,Bold,Modifier.weight(1f),true)
                    Txt(if(e.ref=="Check code")tr("CHECK CODE","क्रमांक तपासा") else e.verdict.label,13,verdictColors(e.verdict).first,Bold)
                }
                Gap(6);Txt(stamp(e.at)+"   ·   "+elapsed(e.ms),13,Grey)
                Txt((if(e.exercise)tr("Practice · ","सराव · ")else "")+e.via+"  "+e.ref,13,Grey)
            };Gap(8)
        }
    }
    if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text(tr("Erase saved checks?","नोंदी हटवायच्या?"))},
        text={Text(tr("This deletes all checks on this phone. Exported copies remain.","या फोनवरील सर्व नोंदी हटतील. निर्यात केलेल्या प्रती कायम राहतील."))},
        confirmButton={TextButton({if(disable)logs(false)else clearHistory();confirm=false}){Text(tr("Erase","हटवा"),color=Fire)}},
        dismissButton={TextButton({confirm=false}){Text(tr("Cancel","रद्द"))}})
}
@Composable fun About(m:Station)=with(m){
    Panel(Ocean){Txt("BatchSakshi",25,White,Bold);Txt("NovYX    /    FH-2    /    1.2 pilot",14,Mint)}
    Gap();Hint(tr("Training prototype. Check the original bulletin with a pharmacist. Never use these results to change treatment.","सरावासाठी नमुना. मूळ सूचना औषधतज्ज्ञांसोबत तपासा. या निकालावरून उपचार बदलू नका."),true)
    Gap()
    Verdict.entries.forEach{v->Txt(v.label,16,verdictColors(v).first,Bold)
        Txt(if(v==Verdict.UNKNOWN)tr("A reliable answer needs clearer input or newer coverage.","खात्रीसाठी स्पष्ट क्रमांक किंवा नवीन यादी आवश्यक आहे.") else guidance(v),14,Grey);Gap()}
    Txt(tr("Source limits","संग्रहाच्या मर्यादा"),18,Ink,Bold)
    Gap(5);Txt(tr("NSQ means Not of Standard Quality. Spurious notices are separate and may include investigations. A notice alone is not a recall order. ${number(library?.missingCodes?:0)} rows lack indexed codes. Normal checks use $tableTotal portal tables and $pdfTotal PDFs. Practice uses the original nine PDFs.","NSQ म्हणजे दर्जाच्या निकषांमध्ये अपयश. बनावट औषधांबद्दलच्या सूचना वेगळ्या आहेत. चौकशी सुरू असू शकते. सूचना म्हणजे परत मागवण्याचा आदेश नाही. ${number(library?.missingCodes?:0)} नोंदींमध्ये शोधता येणारा क्रमांक नाही. $tableTotal तक्ते व $pdfTotal PDF तपासले जातात. सरावात मूळ नऊ PDF वापरले जातात."),14,Grey)
    Gap();Txt(tr("Privacy and timing","गोपनीयता आणि वेळ"),18,Ink,Bold);Gap(5)
    Txt(tr("Images stay in memory. The app requests no internet permission. Timing starts at camera or keyboard launch, or when a photo is selected. Retries and confirmation are included. A practice image is not a physical scan.","फोटो फक्त तात्पुरते वापरले जातात. ॲप इंटरनेटची परवानगी मागत नाही. वेळेमध्ये पुन्हा प्रयत्न आणि पुष्टी समाविष्ट आहे. सरावाचा फोटो म्हणजे प्रत्यक्ष स्कॅन नाही."),14,Grey)
    Gap();Txt("CDSCO  ·  CameraX  ·  ML Kit  ·  SQLite",13,Teal,Bold)
}