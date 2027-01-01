package org.novyx.batchsakshi

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private suspend fun photo(analysis:ImageAnalysis,exec:Executor,reader:Reader):Bitmap=
    withTimeout(6000L){
        suspendCancellableCoroutine { c ->
            c.invokeOnCancellation { analysis.clearAnalyzer() }
            analysis.setAnalyzer(exec) { frame ->
                analysis.clearAnalyzer()
                try {
                    if(c.isActive)c.resume(reader.fromCapture(frame))
                }catch(e:Exception){
                    if(c.isActive)c.resumeWithException(e)
                }finally{frame.close()}
            }
        }
    }
@Composable fun CameraView(m:Station)=with(m){
    val ctx=LocalContext.current
    val owner=LocalLifecycleOwner.current
    val scope=rememberCoroutineScope()
    var granted by remember{mutableStateOf(ContextCompat.checkSelfPermission(ctx,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)}
    val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted=it;permissionDenied=!it}
    val preview=remember{PreviewView(ctx).apply{implementationMode=PreviewView.ImplementationMode.COMPATIBLE;scaleType=PreviewView.ScaleType.FIT_CENTER}}
    val exec=remember{ContextCompat.getMainExecutor(ctx)}
    val frames=remember{java.util.concurrent.Executors.newSingleThreadExecutor()}
    DisposableEffect(Unit){onDispose{frames.shutdown()}}
    var cam by remember{mutableStateOf<Camera?>(null)}
    var failedCam by remember{mutableStateOf(false)}
    var working by remember{mutableStateOf(false)}
    var torch by remember{mutableStateOf(false)}
    val capture=remember{ImageAnalysis.Builder()
        .setResolutionSelector(androidx.camera.core.resolutionselector.ResolutionSelector.Builder()
            .setResolutionStrategy(androidx.camera.core.resolutionselector.ResolutionStrategy(android.util.Size(1600,1200),
                androidx.camera.core.resolutionselector.ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)).build())
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()}
    LaunchedEffect(Unit){if(!granted && !permissionDenied)request.launch(Manifest.permission.CAMERA)}
    if(granted)DisposableEffect(owner,ctx){
        val provider=ProcessCameraProvider.getInstance(ctx)
        var live=true
        val source=Preview.Builder().build().also{it.surfaceProvider=preview.surfaceProvider}
        provider.addListener({
            if(live)try{
                val p=provider.get()
                val selector=if(p.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA))CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
                cam=p.bindToLifecycle(owner,selector,source,capture)
                preview.setOnTouchListener{_,event->
                    if(event.action==android.view.MotionEvent.ACTION_UP){
                        val point=preview.meteringPointFactory.createPoint(event.x,event.y)
                        cam?.cameraControl?.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
                        preview.performClick()
                    };true
                }
            }catch(e:Exception){failedCam=true}
        },exec)
        onDispose{live=false;if(provider.isDone)runCatching{provider.get().unbind(source,capture)}}
    }
    Column(Modifier.fillMaxSize().padding(horizontal=18.dp,vertical=10.dp)){
        if(!granted || failedCam){
            Gap(12)
            Hint(if(failedCam)tr("Camera unavailable. Try a photo or manual entry.","कॅमेरा उपलब्ध नाही. फोटो किंवा क्रमांक वापरा.") else tr("Allow camera access to read two frames on this device. Images are not saved.","दोन फोटो वाचण्यासाठी कॅमेरा परवानगी द्या. फोटो जतन केले जात नाहीत."),true)
            Gap()
            if(!granted)Action(tr("Allow camera","कॅमेरा परवानगी द्या"),Ic.PhotoCamera){request.launch(Manifest.permission.CAMERA)}
        }else{
            Box(Modifier.weight(1f).fillMaxWidth().clip(Round).background(Ink)){
                AndroidView(factory={preview},modifier=Modifier.fillMaxSize())
                Row(Modifier.align(Alignment.TopEnd).padding(12.dp).background(Ink.copy(alpha=.8f),Small),verticalAlignment=Alignment.CenterVertically){
                    if(cam?.cameraInfo?.hasFlashUnit()==true)IconButton({torch=!torch;cam?.cameraControl?.enableTorch(torch)}){
                        Glyph(if(torch)Ic.FlashOn else Ic.FlashOff,White,23,tr("Flash","फ्लॅश"))
                    }
                }
                if(working)CircularProgressIndicator(Modifier.align(Alignment.Center),color=Mint)
            }
            Gap();Txt(tr("Tap to focus. Keep the batch code and expiry steady for two shots.","फोकससाठी स्पर्श करा. दोन फोटो होईपर्यंत बॅच आणि मुदत स्थिर ठेवा."),14,Grey);Gap()
            Action(if(working)tr("Reading…","वाचत आहे…") else tr("Capture label","फोटो घ्या"),Ic.PhotoCamera,!working && cam!=null){
                working=true
                scope.launch{
                    try{
                        capture.targetRotation=preview.display?.rotation?:Surface.ROTATION_0
                        val reads=mutableListOf<Reading>()
                        var first:Bitmap?=null
                        repeat(2){i->
                            val image=try{ photo(capture,frames,reader) }catch(ex:Exception){
                                if(ex is CancellationException && ex !is TimeoutCancellationException)throw ex
                                requireNotNull(preview.bitmap)
                            }
                            if(i==0)first=image
                            reads+=reader.bitmap(image)
                            if(i==0)delay(300)
                        }
                        captured(requireNotNull(first),reads)
                    }catch(e:Exception){if(e !is CancellationException){android.util.Log.w("BatchSakshi","Capture failed",e);failure()}}
                    finally{working=false}
                }
            }
        }
        Gap(9)
        Action(tr("Enter manually","हाताने क्रमांक लिहा"),Ic.Keyboard,active=!working,alt=true){start("Manual",true)}
    }
}