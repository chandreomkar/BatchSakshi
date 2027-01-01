package org.novyx.batchsakshi

import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.InputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class Reader {
    private val engine=lazy{TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)}
    private val model get()=engine.value
    fun close(){if(engine.isInitialized())model.close()}
    suspend fun bitmap(b:Bitmap):Reading=suspendCancellableCoroutine{c->
        model.process(InputImage.fromBitmap(b,0)).addOnSuccessListener {
            if(c.isActive){
                val parsed=Engine.parse(it.text)
                // A cropped number can look consistent on both frames. Check the bounds of its digits.
                val clipped=it.textBlocks.any{block -> block.lines.any{line ->
                    line.elements.any { element ->
                        val box=element.boundingBox
                        val piece=Engine.key(element.text)
                        box!=null && piece.any(Char::isDigit) &&
                            (box.left<=b.width*0.018f || box.right>=b.width*0.982f ||
                                box.top<=b.height*0.012f || box.bottom>=b.height*0.988f) &&
                            parsed.codes.any{code->Engine.key(code).contains(piece) || piece.contains(Engine.key(code))}
                    }
                }}
                c.resume(parsed.copy(clipped=clipped))
            }
        }.addOnFailureListener{if(c.isActive)c.resumeWithException(it)}
            .addOnCanceledListener{c.cancel()}
    }
    fun fromCapture(p:ImageProxy):Bitmap = rotate(p.toBitmap(),p.imageInfo.rotationDegrees)
    private fun decode(open:()->InputStream):Bitmap{
        val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true;inSampleSize=1}
        open().use{BitmapFactory.decodeStream(it,null,opt)}
        require(opt.outWidth>0 && opt.outHeight>0)
        opt.inJustDecodeBounds=false
        while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize>2200)opt.inSampleSize*=2
        return requireNotNull(open().use{BitmapFactory.decodeStream(it,null,opt)})
    }
    private fun rotate(b:Bitmap,deg:Int):Bitmap=if(deg==0)b else
        Bitmap.createBitmap(b,0,0,b.width,b.height,Matrix().apply{postRotate(deg.toFloat())},true)
    fun fromUri(context:Context,uri:Uri):Bitmap{
        fun open()=requireNotNull(context.contentResolver.openInputStream(uri))
        val angle=runCatching{open().use{ExifInterface(it).rotationDegrees}}.getOrDefault(0)
        return rotate(decode(::open),angle)
    }
}