package org.novyx.batchsakshi

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.*
import androidx.compose.ui.Alignment.Companion.CenterVertically

val Ink=Color(0xFF132C32)
val Ocean=Color(0xFF073B38)
val Teal=Color(0xFF006E5D)
val Mint=Color(0xFFA0F0CD)
val Soft=Color(0xFFE1F5EE)
val Cloud=Color(0xFFF5F8F7)
val Line=Color(0xFFDCE5E3)
val Grey=Color(0xFF516767)
val Fire=Color(0xFFA52426)
val Rose=Color(0xFFFFE8E7)
val Gold=Color(0xFF884B05)
val Cream=Color(0xFFFFF1D8)
val White=Color.White
val Round=RoundedCornerShape(18.dp)
val Small=RoundedCornerShape(13.dp)
val Bold=FontWeight.Bold
val Ic=Icons.Rounded
val Mono=FontFamily.Monospace
val UI=lightColorScheme(primary=Teal,onPrimary=White,surface=White,onSurface=Ink,background=Cloud,
    onBackground=Ink,outline=Line,secondaryContainer=Soft,onSecondaryContainer=Teal,surfaceContainer=White)
class MainActivity:ComponentActivity(){
    val station by viewModels<Station>()
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MaterialTheme(colorScheme=UI){ App(station) } }
    }
}
@Composable fun Gap(n:Int=12)=Spacer(Modifier.height(n.dp))
@Composable fun Space(n:Int=10)=Spacer(Modifier.width(n.dp))
@Composable fun Txt(s:String,size:Int=15,c:Color=Ink,weight:FontWeight=FontWeight.Normal,
                    mod:Modifier=Modifier,mono:Boolean=false){
    Text(s,mod,c,fontSize=size.sp,fontWeight=weight,fontFamily=if(mono)Mono else FontFamily.SansSerif,
        lineHeight=(size+if(size>22)6 else 5).sp,letterSpacing=if(size>=23)(-0.6).sp else 0.sp)
}
@Composable fun Glyph(v:ImageVector,c:Color=Teal,sz:Int=22,desc:String?=null)=Icon(v,desc,Modifier.size(sz.dp),tint=c)
@Composable fun BoxIcon(v:ImageVector,c:Color=Teal,bg:Color=Soft,sz:Int=43){
    Box(Modifier.size(sz.dp).background(bg,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Glyph(v,c,sz/2+1)}
}
@Composable fun Panel(color:Color=White,space:Int=16,mod:Modifier=Modifier,body:@Composable ColumnScope.()->Unit){
    Column(mod.fillMaxWidth().clip(Round).background(color).then(if(color==White)Modifier.border(1.dp,Line,Round) else Modifier)
        .padding(space.dp),content=body)
}
@Composable fun Action(title:String,icon:ImageVector?=null,active:Boolean=true,alt:Boolean=false,
                       mod:Modifier=Modifier,base:Color=Teal,fg:Color=White,onTap:()->Unit){
    val ink=if(!active)Grey else if(alt)Teal else fg
    Surface(onClick=onTap,modifier=mod.fillMaxWidth().heightIn(min=52.dp),enabled=active,shape=Small,
        color=if(!active)Line else if(alt)White else base,contentColor=ink,
        border=if(alt)BorderStroke(1.dp,Line)else null){
        Row(Modifier.padding(horizontal=12.dp,vertical=12.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=CenterVertically){
            if(icon!=null){Glyph(icon,ink,22);Space(9)}
            Txt(title,16,ink,Bold)
        }
    }
}
@Composable fun LineItem(icon:ImageVector,title:String,subtitle:String="",click:()->Unit){
    Row(Modifier.fillMaxWidth().clip(Small).clickable(onClick=click).padding(vertical=10.dp,horizontal=4.dp),verticalAlignment=CenterVertically){
        BoxIcon(icon);Space(13)
        Column(Modifier.weight(1f)){Txt(title,16,Ink,Bold);if(subtitle!="")Txt(subtitle,13,Grey)}
        Space(6);Glyph(Icons.AutoMirrored.Rounded.KeyboardArrowRight,Grey,23)
    }
}
@Composable fun Field(title:String,value:String,hint:String="",onChange:(String)->Unit){
    OutlinedTextField(value=value,onValueChange={onChange(it.take(40))},modifier=Modifier.fillMaxWidth(),singleLine=true,
        label={Text(title)},placeholder={Text(hint,color=Grey)},shape=Small,
        textStyle=TextStyle(fontFamily=Mono,fontWeight=Bold,fontSize=18.sp,color=Ink),
        keyboardOptions=KeyboardOptions(capitalization=KeyboardCapitalization.Characters,autoCorrectEnabled=false),
        colors=OutlinedTextFieldDefaults.colors(unfocusedBorderColor=Color(0xFF8FA6A2),unfocusedContainerColor=White,focusedContainerColor=White))
}
@Composable fun Hint(s:String,alert:Boolean=false){
    Row(Modifier.fillMaxWidth().background(if(alert)Cream else Soft,Small).padding(13.dp),verticalAlignment=Alignment.Top){
        val color=if(alert)Gold else Ocean
        Glyph(if(alert)Ic.WarningAmber else Ic.Info,color,19);Space(9);Txt(s,13,color,FontWeight.Medium)
    }
}
@Composable fun App(m:Station)=with(m){
    val ctx=LocalContext.current
    val top=screen in listOf(Screen.HOME,Screen.LIBRARY,Screen.LOG)
    BackHandler(!top||screen!=Screen.HOME||busy){back()}
    LaunchedEffect(message){
        if(message.isNotEmpty()){Toast.makeText(ctx,message,Toast.LENGTH_LONG).show();message=""}
    }
    Scaffold(containerColor=Cloud,contentWindowInsets=WindowInsets(0),
        topBar={Column(Modifier.background(Cloud).statusBarsPadding()){
            Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=if(top)20.dp else 8.dp),verticalAlignment=CenterVertically){
                if(top){
                    Image(painterResource(R.drawable.ic_app),null,Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)));Space(9)
                    Txt("BatchSakshi",21,Ocean,FontWeight.ExtraBold)
                }else{
                    IconButton({back()}){Glyph(Icons.AutoMirrored.Rounded.ArrowBack,Ink,24,tr("Back","मागे"))}
                    Txt(when(screen){
                        Screen.SCAN->tr("Scan label","लेबल स्कॅन करा")
                        Screen.TYPE->tr("Manual entry","क्रमांक टाइप करा")
                        Screen.REVIEW->tr("Check the reading","वाचन तपासा")
                        Screen.RESULT->tr("Screening result","तपासणी निकाल")
                        Screen.VERIFY->tr("Confirm details","तपशील तपासा")
                        Screen.TRAINING->tr("Practice lab","सराव")
                        Screen.PAGE->tr("Original notice","मूळ सूचना")
                        else->tr("About this pilot","या चाचणीबद्दल")
                    },18,Ink,Bold,Modifier.weight(1f))
                }
                if(top)Spacer(Modifier.weight(1f))
                Row(Modifier.clip(CircleShape).clickable{language()}.padding(4.dp).background(White,CircleShape).border(1.dp,Line,CircleShape).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=CenterVertically){
                    Glyph(Ic.Translate,Ocean,17);Space(6);Txt(tr("मराठी","English"),14,Ocean,Bold)
                }
            }
            if(exercise)Row(Modifier.fillMaxWidth().background(Cream).padding(horizontal=20.dp,vertical=6.dp),verticalAlignment=CenterVertically){
                Glyph(Ic.Science,Gold,17);Space(7);Txt(tr("PRACTICE ONLY   /   2025 archive","फक्त सराव   /   २०२५ संग्रह"),12,Gold,Bold)
            }
        }},
        bottomBar={if(top) NavigationBar(containerColor=White,tonalElevation=0.dp){
            listOf(Triple(Screen.HOME,Ic.CenterFocusStrong,tr("Check","तपासा")),
                Triple(Screen.LIBRARY,Ic.FolderOpen,tr("Notices","सूचना")),
                Triple(Screen.LOG,Ic.History,tr("History","इतिहास"))).forEach{(s,i,t)->
                NavigationBarItem(screen==s,{go(s)},icon={Icon(i,null)},label={Text(t,fontWeight=Bold)},
                    colors=NavigationBarItemDefaults.colors(selectedIconColor=Teal,selectedTextColor=Teal,indicatorColor=Soft,
                        unselectedIconColor=Grey,unselectedTextColor=Grey))
            }
        }}
    ){pad->
        Box(Modifier.fillMaxSize().padding(pad).imePadding().then(if(top)Modifier else Modifier.navigationBarsPadding()),contentAlignment=Alignment.TopCenter){
            key(screen){
                when{
                    busy ->Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally){
                        CircularProgressIndicator();Gap();Txt(tr("Processing on this device…","फोनवर प्रक्रिया सुरू आहे…"))
                    }
                    issue ->Column(Modifier.padding(20.dp)){Hint(tr("Archive unavailable. Restore the original files.","संग्रह उपलब्ध नाही. मूळ फाइल पुन्हा जोडा."),true);Gap()
                        Action(tr("Restore archive","संग्रह पुन्हा जोडा")){manage("restore")}}
                    screen==Screen.SCAN -> CameraView(this@with)
                    screen==Screen.PAGE -> EvidencePage(this@with)
                    else ->Column(Modifier.widthIn(max=600.dp).fillMaxHeight().verticalScroll(rememberScrollState())
                        .padding(start=20.dp,end=20.dp,top=10.dp,bottom=28.dp)){
                        when(screen){
                            Screen.HOME->Home(this@with)
                            Screen.TYPE,Screen.REVIEW->Input(this@with)
                            Screen.RESULT->Results(this@with)
                            Screen.VERIFY->Verify(this@with)
                            Screen.LIBRARY->Notices(this@with)
                            Screen.LOG->History(this@with)
                            Screen.TRAINING->Practice(this@with)
                            else->About(this@with)
                        }
                    }
                }
            }
        }
    }
}
@Composable fun Home(m:Station)=with(m){
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){it?.let{u->image(uri=u)}}
    Gap(2)
    Txt(tr("Medicine batch check","औषधाची बॅच तपासा"),27,Ink,FontWeight.ExtraBold)
    Gap(5)
    Txt(tr("Search saved CDSCO notices without internet.","इंटरनेटशिवाय जतन केलेल्या CDSCO सूचना शोधा."),15,Grey)
    Gap(19)
    Panel(Ocean,20){
        Row(Modifier.fillMaxWidth(),verticalAlignment=CenterVertically){
            Column(Modifier.weight(1f)){
                Row(verticalAlignment=CenterVertically){Glyph(Ic.CloudOff,Mint,17);Space(7);Txt(tr("OFFLINE","ऑफलाइन"),12,Mint,Bold)}
                Gap(10);Txt(tr("Scan a label","लेबल स्कॅन करा"),25,White,Bold)
                Gap(5);Txt(tr("Fill the frame with the batch number and expiry.","बॅच क्रमांक आणि मुदत दिसू द्या."),14,Color(0xFFD4E9E3))
            }
            Space(10)
            Box(Modifier.size(93.dp),contentAlignment=Alignment.Center){
                Glyph(Ic.CropFree,Mint,93)
                Glyph(Ic.Medication,White,51)
            }
        }
        Gap(19);Action(tr("Open camera","कॅमेरा उघडा"),Ic.PhotoCamera,base=Mint,fg=Ocean){start("Camera")}
    }
    Gap(12)
    Row(horizontalArrangement=Arrangement.spacedBy(11.dp)){
        Action(tr("Type batch","क्रमांक लिहा"),Ic.Keyboard,alt=true,mod=Modifier.weight(1f)){start("Manual")}
        Action(tr("Use photo","फोटो निवडा"),Ic.Image,alt=true,mod=Modifier.weight(1f)){pick.launch("image/*")}
    }
    Gap(21)
    Txt(tr("On this device","या फोनवर"),18,Ink,Bold)
    Gap(10)
    Panel {
        Row(verticalAlignment=CenterVertically){
            BoxIcon(Ic.Inventory2);Space()
            Column(Modifier.weight(1f)){
                Txt(tr("$linkTotal batch links","$linkTotal बॅच संदर्भ"),16,Ink,Bold)
                Txt(tr("CDSCO  ·  Jan 2019 to Nov 2026","CDSCO  ·  जाने. २०१९ ते नोव्हें. २०२६"),13,Grey)
            }
            IconButton({go(Screen.LIBRARY)}){Glyph(Icons.AutoMirrored.Rounded.ArrowForward,Teal,22,tr("Open notices","सूचना उघडा"))}
        }
        Gap(12)
        Hint(if(failed)tr("Import rejected. Earlier alerts remain available.","नवीन फाइल नाकारली. जुन्या सूचना उपलब्ध आहेत.")
             else tr("Partial offline index. A missing result cannot establish safety.","अपूर्ण संग्रह. यादीत नाव नसले तरी औषध सुरक्षित असल्याची खात्री नाही."),true)
    }
    Gap(10)
    LineItem(Ic.Science,tr("Practice lab","सराव"),tr("Try 10 labels with on-device OCR","फोनवर १० लेबल वाचून पाहा")){go(Screen.TRAINING)}
    LineItem(Ic.Info,tr("About this pilot","या चाचणीबद्दल"),tr("Data limits, privacy and instructions","माहितीच्या मर्यादा आणि गोपनीयता")){go(Screen.INFO)}
}
