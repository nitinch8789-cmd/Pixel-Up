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

class MainActivity : Activity() {
    private var original: Bitmap? = null
    private lateinit var image: ImageView
    private lateinit var status: TextView
    private var brightness = 0f
    private var contrast = 1f
    private var saturation = 1f
    private val pick = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val outer = LinearLayout(this).apply { orientation = 1; setBackgroundColor(Color.rgb(12,15,22)) }
        val header = LinearLayout(this).apply { orientation = 1; setPadding(24,24,24,12) }
        val title = TextView(this).apply { text = "PIXEL-UP ✦"; textSize = 27f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
        val subtitle = TextView(this).apply { text = "PHOTO ENHANCER  •  EDIT YOUR MOMENTS"; textSize = 11f; setTextColor(Color.rgb(155,170,190)) }
        header.addView(title); header.addView(subtitle); outer.addView(header)
        image = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setBackgroundColor(Color.rgb(22,26,35)) }
        outer.addView(image, LinearLayout.LayoutParams(-1, 0, 1f).apply { setMargins(16,8,16,8) })
        status = TextView(this).apply { text = "Choose a photo to begin"; textSize=13f; setTextColor(Color.LTGRAY); gravity=Gravity.CENTER; setPadding(8,8,8,8) }
        outer.addView(status)
        val controls = LinearLayout(this).apply { orientation=1; setPadding(20,4,20,12) }
        fun slider(label:String, min:Int,max:Int,initial:Int,onValue:(Int)->Unit) {
            val row=LinearLayout(this@MainActivity).apply { orientation=1 }
            val txt=TextView(this@MainActivity).apply { text="$label  $initial";setTextColor(Color.WHITE);textSize=13f }
            val seek=SeekBar(this@MainActivity).apply { this.max=max-min; progress=initial-min }
            seek.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{
                override fun onProgressChanged(s:SeekBar?,p:Int,u:Boolean){val v=p+min;txt.text="$label  $v";onValue(v);preview()}
                override fun onStartTrackingTouch(s:SeekBar?){}
                override fun onStopTrackingTouch(s:SeekBar?){}
            })
            row.addView(txt);row.addView(seek);controls.addView(row)
        }
        slider("Brightness",-100,100,0){brightness=it.toFloat()}
        slider("Contrast",50,200,100){contrast=it/100f}
        slider("Saturation",0,200,100){saturation=it/100f}
        outer.addView(controls)
        val buttons=LinearLayout(this).apply{orientation=0;setPadding(16,8,16,18)}
        fun actionButton(label:String,fn:()->Unit){buttons.addView(Button(this@MainActivity).apply{text=label;setOnClickListener{fn()}},LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(4,0,4,0)})}
        actionButton("SELECT PHOTO"){choosePhoto()}
        actionButton("AUTO"){autoEnhance()}
        actionButton("RESET"){reset()}
        actionButton("SAVE"){save()}
        outer.addView(buttons)
        val disclaimer=TextView(this).apply{text="Local editing tools • AI restoration/upscaling models not yet integrated";textSize=10f;setTextColor(Color.rgb(135,145,160));gravity=Gravity.CENTER;setPadding(10,0,10,12)}
        outer.addView(disclaimer)
        setContentView(outer)
    }
    private fun choosePhoto(){val i=Intent(Intent.ACTION_GET_CONTENT).apply{type="image/*"};startActivityForResult(i,pick)}
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(requestCode==pick&&resultCode==RESULT_OK){data?.data?.let{uri->try{contentResolver.openInputStream(uri)?.use{original=BitmapFactory.decodeStream(it)};reset();status.text="Photo loaded • Adjust controls below"}catch(e:Exception){status.text="Unable to load this image"}}}}
    private fun preview(){val b=original?:return;image.setColorFilter(ColorMatrixColorFilter(matrix()));image.setImageBitmap(b);status.text="Adjustment preview"}
    private fun matrix():ColorMatrix {
        val cm=ColorMatrix();cm.setSaturation(saturation)
        val c=contrast;val t=brightness+(128f*(1f-c))
        val adj=ColorMatrix(floatArrayOf(c,0f,0f,0f,t,0f,c,0f,0f,t,0f,0f,c,0f,t,0f,0f,0f,1f,0f))
        cm.postConcat(adj);return cm
    }
    private fun autoEnhance(){if(original==null){status.text="Select a photo first";return};brightness=4f;contrast=1.18f;saturation=1.12f;preview();status.text="Auto preset applied"}
    private fun reset(){brightness=0f;contrast=1f;saturation=1f;image.clearColorFilter();original?.let{image.setImageBitmap(it)};status.text=if(original==null)"Choose a photo to begin" else "Original photo"}
    private fun render():Bitmap? {val b=original?:return null;val out=Bitmap.createBitmap(b.width,b.height,Bitmap.Config.ARGB_8888);val canvas=Canvas(out);val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{colorFilter=ColorMatrixColorFilter(matrix())};canvas.drawBitmap(b,0f,0f,paint);return out}
    private fun save(){val b=render()?:run{status.text="Choose a photo first";return};try{val values=android.content.ContentValues().apply{put(android.provider.MediaStore.Images.Media.DISPLAY_NAME,"PixelUp_${System.currentTimeMillis()}.jpg");put(android.provider.MediaStore.Images.Media.MIME_TYPE,"image/jpeg")};val uri=contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values)?:return;contentResolver.openOutputStream(uri)?.use{b.compress(Bitmap.CompressFormat.JPEG,95,it)};status.text="Saved to gallery ✓"}catch(e:Exception){status.text="Save failed: ${e.message}"}}
}
