package com.pixelup
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import android.view.View
import android.widget.FrameLayout

class MainActivity : Activity() {
 private var original:Bitmap?=null
 private lateinit var image:ImageView
 private lateinit var placeholder:TextView
 private lateinit var status:TextView
 private var brightness=0f
 private var contrast=1f
 private var saturation=1f
 private val pick=100
 private val accent=Color.rgb(0,200,170)
 private val bg=Color.rgb(12,15,22)
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  val scroll=ScrollView(this).apply{setBackgroundColor(bg)}
  val outer=LinearLayout(this).apply{orientation=1;setPadding(16,16,16,18);setBackgroundColor(bg)}
  scroll.addView(outer)
  val header=LinearLayout(this).apply{orientation=1;setPadding(4,8,4,16)}
  val title=TextView(this).apply{text="PIXEL-UP ✦";textSize=28f;setTextColor(Color.WHITE);typeface=Typeface.DEFAULT_BOLD}
  val subtitle=TextView(this).apply{text="PHOTO STUDIO";textSize=12f;setTextColor(accent);letterSpacing=1.3f}
  header.addView(title);header.addView(subtitle);outer.addView(header)
  val frame=FrameLayout(this).apply{setBackgroundColor(Color.rgb(24,29,39))}
  image=ImageView(this).apply{scaleType=ImageView.ScaleType.FIT_CENTER;setPadding(8,8,8,8)}
  frame.addView(image,FrameLayout.LayoutParams(-1,-1))
  placeholder=TextView(this).apply{text="✦\n\nSelect an image to start editing\n\nTap SELECT PHOTO";gravity=Gravity.CENTER;textSize=16f;setTextColor(Color.rgb(160,174,190))}
  frame.addView(placeholder,FrameLayout.LayoutParams(-1,-1))
  outer.addView(frame,LinearLayout.LayoutParams(-1,300).apply{setMargins(0,0,0,12)})
  status=TextView(this).apply{text="No image selected";textSize=12f;setTextColor(Color.rgb(150,160,175));gravity=Gravity.CENTER;setPadding(0,4,0,12)}
  outer.addView(status)
  outer.addView(TextView(this).apply{text="LIGHT & COLOR";textSize=12f;typeface=Typeface.DEFAULT_BOLD;letterSpacing=1f;setTextColor(accent);setPadding(2,8,0,8)})
  val controls=LinearLayout(this).apply{orientation=1}
  fun slider(label:String,min:Int,max:Int,initial:Int,onValue:(Int)->Unit){
   val row=LinearLayout(this@MainActivity).apply{orientation=1;setPadding(2,4,2,4)}
   val txt=TextView(this@MainActivity).apply{text="$label    $initial";setTextColor(Color.WHITE);textSize=14f}
   val seek=SeekBar(this@MainActivity).apply{this.max=max-min;progress=initial-min;progressTintList=android.content.res.ColorStateList.valueOf(accent);thumbTintList=android.content.res.ColorStateList.valueOf(accent)}
   seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){val v=p+min;txt.text="$label    $v";onValue(v);preview()};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){}})
   row.addView(txt);row.addView(seek);controls.addView(row)
  }
  slider("Brightness",-100,100,0){brightness=it.toFloat()}
  slider("Contrast",50,200,100){contrast=it/100f}
  slider("Saturation",0,200,100){saturation=it/100f}
  outer.addView(controls)
  val actions=LinearLayout(this).apply{orientation=1}
  val row1=LinearLayout(this).apply{orientation=0}
  val row2=LinearLayout(this).apply{orientation=0}
  fun button(parent:LinearLayout,label:String,primary:Boolean=false,fn:()->Unit){val b=Button(this@MainActivity).apply{text=label;isAllCaps=false;textSize=14f;setTextColor(if(primary)Color.BLACK else Color.WHITE);backgroundTintList=android.content.res.ColorStateList.valueOf(if(primary)accent else Color.rgb(40,47,60));setOnClickListener{fn()}};parent.addView(b,LinearLayout.LayoutParams(0,54,1f).apply{setMargins(4,5,4,5)})}
  button(row1,"＋ Select photo",true){choosePhoto()};button(row1,"✦ Auto enhance"){autoEnhance()}
  button(row2,"Reset"){reset()};button(row2,"Save image",true){save()}
  actions.addView(row1);actions.addView(row2);outer.addView(actions)
  outer.addView(TextView(this).apply{text="Basic editing tools are active. AI restoration and upscaling are not yet available.";textSize=11f;setTextColor(Color.rgb(120,135,155));gravity=Gravity.CENTER;setPadding(8,12,8,4)})
  setContentView(scroll)
 }
 private fun choosePhoto(){startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply{type="image/*"},pick)}
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==pick&&resultCode==RESULT_OK){data?.data?.let{try{contentResolver.openInputStream(it)?.use{stream->original=BitmapFactory.decodeStream(stream)};placeholder.visibility=View.GONE;reset();status.text="Image loaded"}catch(e:Exception){status.text="Unable to load image"}}}}
 private fun preview(){val b=original?:return;image.setColorFilter(ColorMatrixColorFilter(matrix()));image.setImageBitmap(b);placeholder.visibility=View.GONE;status.text="Editing preview"}
 private fun matrix():ColorMatrix{val cm=ColorMatrix();cm.setSaturation(saturation);val c=contrast;val t=brightness+128f*(1f-c);val adj=ColorMatrix(floatArrayOf(c,0f,0f,0f,t,0f,c,0f,0f,t,0f,0f,c,0f,t,0f,0f,0f,1f,0f));cm.postConcat(adj);return cm}
 private fun autoEnhance(){if(original==null){status.text="Select a photo first";return};brightness=4f;contrast=1.18f;saturation=1.12f;preview();status.text="Auto preset applied"}
 private fun reset(){brightness=0f;contrast=1f;saturation=1f;image.clearColorFilter();original?.let{image.setImageBitmap(it)};status.text=if(original==null)"No image selected" else "Original image"}
 private fun render():Bitmap?{val b=original?:return null;val out=Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888);Canvas(out).drawBitmap(b,0f,0f,Paint(Paint.ANTI_ALIAS_FLAG).apply{colorFilter=ColorMatrixColorFilter(matrix())});return out}
 private fun save(){val b=render()?:run{status.text="Select a photo first";return};try{val values=android.content.ContentValues().apply{put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,"PixelUp_${System.currentTimeMillis()}.jpg");put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/jpeg")};val uri=contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:return;contentResolver.openOutputStream(uri)?.use{b.compress(Bitmap.CompressFormat.JPEG,95,it)};status.text="Saved to gallery ✓"}catch(e:Exception){status.text="Save failed: ${e.message}"}}
}