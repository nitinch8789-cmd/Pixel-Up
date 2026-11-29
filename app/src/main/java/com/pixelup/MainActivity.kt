package com.pixelup
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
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
 private val accent=Color.rgb(0,210,175)
 private val bg=Color.rgb(12,15,22)
 private val modelUrl="https://assets.xlab.my/models/RealESRGAN_x4plus.onnx"
 private val tile=128
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  val root=LinearLayout(this).apply{orientation=1;setPadding(20,22,20,24);setBackgroundColor(bg)}
  root.addView(TextView(this).apply{text="PIXEL-UP ✦";textSize=30f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.WHITE)})
  root.addView(TextView(this).apply{text="AI PHOTO ENHANCER";textSize=12f;letterSpacing=2f;setTextColor(accent);setPadding(0,4,0,20)})
  val frame=FrameLayout(this).apply{setBackgroundColor(Color.rgb(24,29,39))}
  preview=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_CENTER}
  frame.addView(preview,FrameLayout.LayoutParams(-1,-1))
  empty=TextView(this).apply{text="✦\n\nChoose a photo\nto enhance";gravity=Gravity.CENTER;textSize=18f;setTextColor(Color.rgb(160,174,190))}
  frame.addView(empty,FrameLayout.LayoutParams(-1,-1))
  root.addView(frame,LinearLayout.LayoutParams(-1,0,1f).apply{setMargins(0,0,0,16)})
  status=TextView(this).apply{text="Select a photo to begin";gravity=Gravity.CENTER;textSize=14f;setTextColor(Color.rgb(165,175,190));setPadding(0,0,0,16)}
  root.addView(status)
  val choose=Button(this).apply{text="Choose Photo";isAllCaps=false;textSize=16f;backgroundTintList=android.content.res.ColorStateList.valueOf(Color.rgb(39,48,61));setTextColor(Color.WHITE);setOnClickListener{pickPhoto()}}
  root.addView(choose,LinearLayout.LayoutParams(-1,56).apply{setMargins(0,0,0,10)})
  enhance=Button(this).apply{text="✦  AI ENHANCE  (4×)";isAllCaps=false;textSize=17f;typeface=Typeface.DEFAULT_BOLD;backgroundTintList=android.content.res.ColorStateList.valueOf(accent);setTextColor(Color.BLACK);setOnClickListener{runEnhance()}}
  root.addView(enhance,LinearLayout.LayoutParams(-1,60).apply{setMargins(0,0,0,10)})
  save=Button(this).apply{text="Save Enhanced Photo";isAllCaps=false;backgroundTintList=android.content.res.ColorStateList.valueOf(Color.rgb(39,48,61));setTextColor(Color.WHITE);isEnabled=false;setOnClickListener{saveImage()}}
  root.addView(save,LinearLayout.LayoutParams(-1,54))
  setContentView(root)
 }
 private fun pickPhoto(){startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply{type="image/*"},10)}
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==10&&resultCode==RESULT_OK){data?.data?.let{uri->try{contentResolver.openInputStream(uri)?.use{source=BitmapFactory.decodeStream(it)};source?.let{preview.setImageBitmap(it)};empty.visibility=View.GONE;resultBitmap=null;save.isEnabled=false;status.text="Photo ready—tap AI Enhance";enhance.isEnabled=true}catch(e:Exception){status.text="Could not open photo"}}}}
 private fun runEnhance(){
  val original=source?:run{status.text="Choose a photo first";return}
  enhance.isEnabled=false;save.isEnabled=false;status.text="Preparing AI model…"
  Thread{
   try{
    val model=File(filesDir,"realesrgan.onnx")
    if(!model.exists()){
     URL(modelUrl).openStream().use{input->model.outputStream().use{out->input.copyTo(out)}}
    }
    runOnUiThread{status.text="Running AI enhancement…"}
    val enhanced=process(original,model)
    runOnUiThread{resultBitmap=enhanced;preview.setImageBitmap(enhanced);status.text="AI enhancement finished • 4×";save.isEnabled=true;enhance.isEnabled=true}
   }catch(e:Exception){runOnUiThread{status.text="Enhance failed: ${e.message}";enhance.isEnabled=true}}
  }.start()
 }
 private fun process(src:Bitmap,modelFile:File):Bitmap{
  val env=OrtEnvironment.getEnvironment()
  val opts=OrtSession.SessionOptions()
  opts.setIntraOpNumThreads(2)
  val session=env.createSession(modelFile.absolutePath,opts)
  try{
   val scale= minOf(1f,1000f/maxOf(src.width,src.height))
   val inputBitmap=if(scale<1f)Bitmap.createScaledBitmap(src,(src.width*scale).toInt().coerceAtLeast(1),(src.height*scale).toInt().coerceAtLeast(1),true) else src
   val w=inputBitmap.width;val h=inputBitmap.height
   val out=Bitmap.createBitmap(w*4,h*4,Bitmap.Config.ARGB_8888)
   val canvas=android.graphics.Canvas(out)
   var y=0
   while(y<h){var x=0
    while(x<w){
     val cw=minOf(tile,w-x);val ch=minOf(tile,h-y)
     val patch=Bitmap.createBitmap(tile,tile,Bitmap.Config.ARGB_8888)
     android.graphics.Canvas(patch).drawBitmap(inputBitmap,android.graphics.Rect(x,y,x+cw,y+ch),android.graphics.Rect(0,0,tile,tile),android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
     val buf=FloatBuffer.allocate(3*tile*tile)
     for(py in 0 until tile)for(px in 0 until tile){val c=patch.getPixel(px,py);buf.put(((Color.red(c)/255f)));buf.put(((Color.green(c)/255f)));buf.put(((Color.blue(c)/255f))}
     buf.rewind()
     val nchw=FloatBuffer.allocate(3*tile*tile)
     for(channel in 0..2)for(py in 0 until tile)for(px in 0 until tile){val c=patch.getPixel(px,py);nchw.put((if(channel==0)Color.red(c) else if(channel==1)Color.green(c) else Color.blue(c))/255f)}
     nchw.rewind()
     val tensor=OnnxTensor.createTensor(env,nchw,longArrayOf(1,3,tile.toLong(),tile.toLong()))
     val res=session.run(mapOf(session.inputNames.iterator().next() to tensor))
     val data=(res.get(0).value as Array<Array<Array<FloatArray>>>)[0]
     val tileOut=Bitmap.createBitmap(tile*4,tile*4,Bitmap.Config.ARGB_8888)
     for(oy in 0 until tile*4)for(ox in 0 until tile*4){val r=(data[0][oy][ox]*255).toInt().coerceIn(0,255);val g=(data[1][oy][ox]*255).toInt().coerceIn(0,255);val b=(data[2][oy][ox]*255).toInt().coerceIn(0,255);tileOut.setPixel(ox,oy,Color.rgb(r,g,b))}
     canvas.drawBitmap(tileOut,null,android.graphics.Rect(x*4,y*4,(x+cw)*4,(y+ch)*4),null)
     res.close();tensor.close();patch.recycle();tileOut.recycle()
     x+=tile
    };y+=tile
   }
   if(inputBitmap!==src)inputBitmap.recycle()
   return out
  }finally{session.close();opts.close()}
 }
 private fun saveImage(){
  val b=resultBitmap?:run{status.text="Enhance a photo first";return}
  try{val values=android.content.ContentValues().apply{put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,"PixelUp_AI_${System.currentTimeMillis()}.png");put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/png")};val uri=contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:return;contentResolver.openOutputStream(uri)?.use{b.compress(Bitmap.CompressFormat.PNG,100,it)};status.text="Saved enhanced image ✓"}catch(e:Exception){status.text="Save failed: ${e.message}"}
 }
}