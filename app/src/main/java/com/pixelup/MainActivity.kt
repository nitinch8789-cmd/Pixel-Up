package com.pixelup
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.Canvas
import android.graphics.Paint
import android.view.Gravity
import android.widget.*
import android.view.View
import android.widget.FrameLayout

class MainActivity:Activity(){
 private var source:Bitmap?=null
 private lateinit var preview:ImageView
 private lateinit var empty:TextView
 private lateinit var status:TextView
 private lateinit var enhance:Button
 private val accent=Color.rgb(0,210,175)
 private val bg=Color.rgb(12,15,22)
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  val root=LinearLayout(this).apply{orientation=1;setPadding(20,22,20,24);setBackgroundColor(bg)}
  val brand=TextView(this).apply{text="PIXEL-UP ✦";textSize=30f;typeface=Typeface.DEFAULT_BOLD;setTextColor(Color.WHITE)}
  root.addView(brand)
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
  enhance=Button(this).apply{text="✦  AI ENHANCE";isAllCaps=false;textSize=17f;typeface=Typeface.DEFAULT_BOLD;backgroundTintList=android.content.res.ColorStateList.valueOf(accent);setTextColor(Color.BLACK);setOnClickListener{runEnhance()}}
  root.addView(enhance,LinearLayout.LayoutParams(-1,60).apply{setMargins(0,0,0,10)})
  val save=Button(this).apply{text="Save Enhanced Photo";isAllCaps=false;backgroundTintList=android.content.res.ColorStateList.valueOf(Color.rgb(39,48,61));setTextColor(Color.WHITE);setOnClickListener{saveImage()}}
  root.addView(save,LinearLayout.LayoutParams(-1,54))
  setContentView(root)
 }
 private fun pickPhoto(){startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply{type="image/*"},10)}
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==10&&resultCode==RESULT_OK){data?.data?.let{uri->try{contentResolver.openInputStream(uri)?.use{source=BitmapFactory.decodeStream(it)};source?.let{preview.setImageBitmap(it)};empty.visibility=View.GONE;status.text="Photo ready to enhance";enhance.isEnabled=true}catch(e:Exception){status.text="Could not open photo"}}}}
 private fun runEnhance(){if(source==null){status.text="Choose a photo first";return};status.text="AI model is not connected yet. Enhancement is not being simulated.";Toast.makeText(this,"AI model integration is the next development step.",Toast.LENGTH_LONG).show()}
 private fun saveImage(){status.text="No enhanced image available to save yet"}
}
