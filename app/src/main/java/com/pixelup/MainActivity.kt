package com.pixelup
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import android.view.View
import android.widget.FrameLayout
import java.io.File
import java.net.URL
import java.nio.FloatBuffer
import ai.onnxruntime.*

class MainActivity:Activity(){
 private var source:Bitmap?=null
 private var resultBitmap:Bitmap?=null
 private lateinit var preview:ImageView
 private lateinit var empty:TextView
 private lateinit var status:TextView
 private lateinit var enhance:Button
 private lateinit var save:Button
 private lateinit var compare:Button
 private lateinit var progressBar:ProgressBar
 private var showingOriginal=false
 private var busy=false
 private var processingBitmap:Bitmap?=null
 private val accent=Color.rgb(0,210,175)
 private val bg=Color.rgb(12,15,22)
 private val modelUrl="https://assets.xlab.my/models/RealESRGAN_x4plus.onnx"
 private val tile=128
 private val overlap=24
 private val patch=tile+overlap*2
 private val maxInputSide=768
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  window.statusBarColor=Color.rgb(8,10,15);window.navigationBarColor=Color.rgb(8,10,15)
  val root=LinearLayout(this).apply{orientation=1;setPadding(18,18,18,18);setBackgroundColor(Color.rgb(8,10,15))}
  val header=LinearLayout(this).apply{orientation=1;setPadding(4,8,4,18)}
  header.addView(TextView(this).apply{text="PIXEL-UP";textSize=27f;letterSpacing=1.1f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.WHITE)})
  header.addView(TextView(this).apply{text="AI PHOTO RESTORATION";textSize=11f;letterSpacing=2f;setTextColor(accent);setPadding(0,5,0,0)})
  root.addView(header)
  val frame=FrameLayout(this).apply{background=rounded(Color.rgb(20,24,33),24)}
  preview=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_CENTER;setPadding(8,8,8,8)}
  frame.addView(preview,FrameLayout.LayoutParams(-1,-1))
  empty=TextView(this).apply{text="✦\n\nSELECT AN IMAGE\n\nRestore details, sharpness\nand resolution with AI";gravity=Gravity.CENTER;textSize=16f;letterSpacing=.04f;setTextColor(Color.rgb(175,185,200))}
  frame.addView(empty,FrameLayout.LayoutParams(-1,-1))
  root.addView(frame,LinearLayout.LayoutParams(-1,0,1f).apply{setMargins(0,0,0,16)})
  status=TextView(this).apply{text="Ready for your photo";gravity=Gravity.CENTER;textSize=13f;setTextColor(Color.rgb(170,180,195));setPadding(4,8,4,12)}
  root.addView(status)
  progressBar=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=100;progress=0;visibility=View.GONE;progressTintList=android.content.res.ColorStateList.valueOf(accent)}
  root.addView(progressBar,LinearLayout.LayoutParams(-1,6).apply{setMargins(2,0,2,12)})
  val choose=Button(this).apply{text="＋   Choose photo";isAllCaps=false;textSize=15f;background=rounded(Color.rgb(32,39,51),16);backgroundTintList=null;setTextColor(Color.WHITE);setOnClickListener{pickPhoto()}}
  root.addView(choose,LinearLayout.LayoutParams(-1,54).apply{setMargins(0,0,0,10)})
  enhance=Button(this).apply{text="✦   AI ENHANCE  ·  4×";isAllCaps=false;textSize=16f;typeface=Typeface.DEFAULT_BOLD;background=rounded(accent,16);backgroundTintList=null;setTextColor(Color.rgb(5,16,18));setOnClickListener{runEnhance()}}
  root.addView(enhance,LinearLayout.LayoutParams(-1,58).apply{setMargins(0,0,0,10)})
  val actions=LinearLayout(this).apply{orientation=0}
  save=Button(this).apply{text="Save image";isAllCaps=false;textSize=14f;background=rounded(Color.rgb(32,39,51),14);backgroundTintList=null;setTextColor(Color.WHITE);isEnabled=false;setOnClickListener{saveImage()}}
  actions.addView(save,LinearLayout.LayoutParams(0,52,1f).apply{setMargins(0,0,5,0)})
  compare=Button(this).apply{text="Compare";isAllCaps=false;textSize=14f;background=rounded(Color.rgb(32,39,51),14);backgroundTintList=null;setTextColor(Color.WHITE);isEnabled=false;setOnClickListener{toggleCompare()}}
  actions.addView(compare,LinearLayout.LayoutParams(0,52,1f).apply{setMargins(5,0,0,0)})
  root.addView(actions)
  setContentView(root)
 }
 private fun rounded(color:Int,radiusDp:Int):android.graphics.drawable.GradientDrawable=android.graphics.drawable.GradientDrawable().apply{setColor(color);cornerRadius=radiusDp.toFloat()*resources.displayMetrics.density}
 private fun pickPhoto(){if(busy){status.text="Please wait for current processing to finish";return};startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply{type="image/*"},10)}
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==10&&resultCode==RESULT_OK){data?.data?.let{uri->try{
  val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
  contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,bounds)}
  if(bounds.outWidth<=0||bounds.outHeight<=0)throw IllegalStateException("Invalid image")
  var sample=1;while(bounds.outWidth/sample>2048||bounds.outHeight/sample>2048)sample*=2
  val opts=BitmapFactory.Options().apply{inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888}
  val decoded=contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opts)}?:throw IllegalStateException("Image decode failed")
  val orientation=contentResolver.openInputStream(uri)?.use{ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL)}?:ExifInterface.ORIENTATION_NORMAL
  val matrix=Matrix()
  when(orientation){
   ExifInterface.ORIENTATION_ROTATE_90->matrix.postRotate(90f)
   ExifInterface.ORIENTATION_ROTATE_180->matrix.postRotate(180f)
   ExifInterface.ORIENTATION_ROTATE_270->matrix.postRotate(270f)
   ExifInterface.ORIENTATION_FLIP_HORIZONTAL->matrix.setScale(-1f,1f)
   ExifInterface.ORIENTATION_FLIP_VERTICAL->matrix.setScale(1f,-1f)
   ExifInterface.ORIENTATION_TRANSPOSE->{matrix.setRotate(90f);matrix.postScale(-1f,1f)}
   ExifInterface.ORIENTATION_TRANSVERSE->{matrix.setRotate(270f);matrix.postScale(-1f,1f)}
  }
  source=if(matrix.isIdentity)decoded else Bitmap.createBitmap(decoded,0,0,decoded.width,decoded.height,matrix,true).also{decoded.recycle()}
  resultBitmap?.let{if(!it.isRecycled)it.recycle()};resultBitmap=null
  source?.let{preview.setImageBitmap(it)};empty.visibility=View.GONE;resultBitmap=null;showingOriginal=false;save.isEnabled=false;compare.isEnabled=false;status.text="Photo ready—tap AI Enhance";progressBar.progress=0;progressBar.visibility=View.GONE;enhance.isEnabled=true
 }catch(e:Exception){status.text="Could not open photo: ${e.message}"}}}}
 private fun runEnhance(){
  val original=source?:run{status.text="Choose a photo first";return}
  if(busy)return;busy=true;enhance.isEnabled=false;save.isEnabled=false;progressBar.visibility=View.VISIBLE;progressBar.isIndeterminate=false;progressBar.progress=0;status.text="Preparing AI model…"
  Thread{
   try{
    val model=File(filesDir,"realesrgan.onnx")
    if(!model.exists() || model.length()<1_000_000L){
     statusText("Downloading AI model…")
     val temp=File(filesDir,"realesrgan.tmp")
     val connection=URL(modelUrl).openConnection().apply{connectTimeout=20000;readTimeout=60000}
     val length=connection.contentLengthLong
     connection.getInputStream().use{input->temp.outputStream().use{out->val buf=ByteArray(8192);var count=0L;while(true){val n=input.read(buf);if(n<0)break;out.write(buf,0,n);count+=n;if(length>0){progress((count*100/length).toInt());statusText("Downloading AI model… ${(count/1024/1024)} MB / ${(length/1024/1024)} MB")}}}}
     if(temp.length()<1_000_000L){temp.delete();throw IllegalStateException("Model download appears incomplete—please retry")}
     if(model.exists())model.delete()
     if(!temp.renameTo(model)){temp.delete();throw IllegalStateException("Could not install downloaded model—please retry")}
    }
    runOnUiThread{status.text="Running AI enhancement…";progressBar.progress=0}
    val enhanced=process(original,model)
    runOnUiThread{resultBitmap=enhanced;showingOriginal=false;preview.setImageBitmap(enhanced);status.text="AI enhancement finished • 4×";progressBar.progress=100;save.isEnabled=true;compare.isEnabled=true;compare.text="Compare Original";enhance.isEnabled=true;busy=false}
   }catch(e:Exception){File(filesDir,"realesrgan.tmp").delete();runOnUiThread{status.text="Enhance failed: ${e.message}";progressBar.progress=0;enhance.isEnabled=true;busy=false}}
  }.start()
 }
 private fun statusText(s:String){runOnUiThread{status.text=s}}
 private fun progress(p:Int){runOnUiThread{progressBar.progress=p.coerceIn(0,100)}}
 private fun toggleCompare(){
  val original=source?:return; val enhanced=resultBitmap?:return
  showingOriginal=!showingOriginal;preview.setImageBitmap(if(showingOriginal)original else enhanced);compare.text=if(showingOriginal)"Show Enhanced" else "Compare Original";status.text=if(showingOriginal)"Original photo" else "Enhanced photo"
 }
 private fun process(src:Bitmap,modelFile:File):Bitmap{
  val env=OrtEnvironment.getEnvironment()
  val opts=OrtSession.SessionOptions().apply{setIntraOpNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(1,4))}
  val session=env.createSession(modelFile.absolutePath,opts)
  try{
   // Preserve aspect ratio and process the entire photo in square tiles.
   val scale=minOf(1f,maxInputSide.toFloat()/maxOf(src.width,src.height))
   val inputBitmap=if(scale<1f)Bitmap.createScaledBitmap(src,(src.width*scale).toInt().coerceAtLeast(1),(src.height*scale).toInt().coerceAtLeast(1),true) else src
   val w=inputBitmap.width; val h=inputBitmap.height
   if(w.toLong()*h*16L>160_000_000L)throw IllegalStateException("Image is too large to safely create 4× output")
   val out=Bitmap.createBitmap(w*4,h*4,Bitmap.Config.ARGB_8888)
   processingBitmap=out
   val inputName=session.inputNames.iterator().next()
   val totalTiles=((w+tile-1)/tile)*((h+tile-1)/tile)
   var completed=0
   for(y0 in 0 until h step tile) for(x0 in 0 until w step tile){
    completed++
    if(true){statusText("AI reconstruction: tile $completed of $totalTiles • ${(completed*100/totalTiles)}%");progress(completed*100/totalTiles)}
    val buf=FloatBuffer.allocate(3*patch*patch)
    // Add overlapping context around each tile to reduce visible seams.
    for(ch in 0..2) for(py in 0 until patch) for(px in 0 until patch){
     val sx=(x0+px-overlap).coerceIn(0,w-1); val sy=(y0+py-overlap).coerceIn(0,h-1)
     val pixel=inputBitmap.getPixel(sx,sy)
     val v=when(ch){0->Color.red(pixel);1->Color.green(pixel);else->Color.blue(pixel)}
     buf.put(v/255f)
    }
    buf.rewind()
    val tensor=OnnxTensor.createTensor(env,buf,longArrayOf(1,3,patch.toLong(),patch.toLong()))
    val result=session.run(mapOf(inputName to tensor))
    try{
     val raw=result.get(0).value
     @Suppress("UNCHECKED_CAST")
     val data=raw as Array<Array<Array<FloatArray>>>
     val cw=minOf(tile,w-x0); val ch=minOf(tile,h-y0)
     if(data.size<1 || data[0].size<3 || data[0][0].size<patch*4 || data[0][0][0].size<patch*4) throw IllegalStateException("AI model returned unexpected tile dimensions")
     for(oy in 0 until ch*4) for(ox in 0 until cw*4){
      val syOut=overlap*4+oy; val sxOut=overlap*4+ox
      val r=(data[0][0][syOut][sxOut]*255f).toInt().coerceIn(0,255)
      val g=(data[0][1][syOut][sxOut]*255f).toInt().coerceIn(0,255)
      val b=(data[0][2][syOut][sxOut]*255f).toInt().coerceIn(0,255)
      out.setPixel(x0*4+ox,y0*4+oy,Color.rgb(r,g,b))
     }
    }finally{result.close();tensor.close()}
   }
   statusText("Finishing enhanced image…")
   if(inputBitmap!==src)inputBitmap.recycle()
   processingBitmap=null
   return out
  }finally{
   processingBitmap?.let{if(!it.isRecycled)it.recycle()};processingBitmap=null
   session.close();opts.close()
  }
 }
 private fun saveImage(){
  val b=resultBitmap?:run{status.text="Enhance a photo first";return}
  try{
   val values=android.content.ContentValues().apply{put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,"PixelUp_AI_${System.currentTimeMillis()}.jpg");put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/jpeg")}
   val uri=contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:return
   contentResolver.openOutputStream(uri)?.use{b.compress(Bitmap.CompressFormat.JPEG,95,it)}
   status.text="Saved enhanced image ✓ (JPEG, quality 95)"
  }catch(e:Exception){status.text="Save failed: ${e.message}"}
 }
}