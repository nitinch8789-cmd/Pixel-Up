package com.pixelup

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.widget.*
import android.view.ViewGroup

class MainActivity: Activity() {
 private var original: Bitmap?=null; private var current: Bitmap?=null; private lateinit var image: ImageView
 private val pick=100
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState)
  val root=LinearLayout(this).apply{orientation=1;setPadding(28,24,28,24);setBackgroundColor(Color.rgb(15,17,23))}
  val title=TextView(this).apply{text="PIXEL-UP  ✦";textSize=28f;setTextColor(Color.WHITE)};root.addView(title)
  val subtitle=TextView(this).apply{text="AI PHOTO ENHANCER";textSize=12f;setTextColor(Color.LTGRAY)};root.addView(subtitle)
  image=ImageView(this).apply{adjustViewBounds=true;scaleType=ImageView.ScaleType.FIT_CENTER};root.addView(image,LinearLayout.LayoutParams(-1,0,1f))
  val select=Button(this).apply{text="Choose Photo";setOnClickListener{val i=Intent(Intent.ACTION_GET_CONTENT).apply{type="image/*"};startActivityForResult(i,pick)}};root.addView(select)
  val row=LinearLayout(this); root.addView(row)
  fun button(label:String,fn:()->Unit){row.addView(Button(this).apply{text=label;setOnClickListener{fn()}},LinearLayout.LayoutParams(0,-2,1f))}
  button("Enhance") { enhance() };button("Save") { save() }
  val note=TextView(this).apply{text="Enhance applies image adjustments locally. AI restoration models are planned for a future build.";textColor=Color.LTGRAY;textSize=12f};root.addView(note)
  setContentView(root)
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==pick&&resultCode==RESULT_OK){data?.data?.let{uri->contentResolver.openInputStream(uri)?.use{original=BitmapFactory.decodeStream(it)};current=original;image.setImageBitmap(current)}}}
 private fun enhance(){val b=original?:return;val out=Bitmap.createBitmap(b.width,b.height,b.config?:Bitmap.Config.ARGB_8888);for(y in 0 until b.height)for(x in 0 until b.width){val c=b.getPixel(x,y);fun adj(v:Int)=((v-128)*1.18+128).toInt().coerceIn(0,255);out.setPixel(x,y,Color.rgb(adj(Color.red(c)),adj(Color.green(c)),adj(Color.blue(c))));};current=out;image.setImageBitmap(out);Toast.makeText(this,"Enhancement applied",Toast.LENGTH_SHORT).show()}
 private fun save(){val b=current?:return;try{val values=android.content.ContentValues().apply{put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,"PixelUp_${System.currentTimeMillis()}.jpg");put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/jpeg")};val uri=contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:return;contentResolver.openOutputStream(uri)?.use{b.compress(Bitmap.CompressFormat.JPEG,95,it)};Toast.makeText(this,"Saved to gallery",Toast.LENGTH_LONG).show()}catch(e:Exception){Toast.makeText(this,e.message,Toast.LENGTH_LONG).show()}}
}
