package com.freeimagestudio.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Build;
import android.content.Intent;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import android.util.Base64;

public class MainActivity extends Activity {
  final int BG=0xff0d0c16, SURFACE=0xff19182a, FG=0xfff5f1ff, MUTED=0xffb4acc9, PURPLE=0xff8058f7;
  Handler main=new Handler(Looper.getMainLooper());
  LinearLayout root, gallery;
  EditText prompt, endpoint;
  Spinner model, mode, ratio;
  TextView status, selectedImage;
  Button generate, compare;
  byte[] sourceImage=null;
  Bitmap lastBitmap;
  Uri lastSaved;
  final String[] models={"Sana - Pollinations Classic (مجاني محدود)","Animagine XL - خادمي","SDXL - خادمي","FLUX - خادمي","نموذج تلقائي - خادمي"};
  final String[] modes={"إنشاء صورة","تعديل الصورة المرفوعة","تغيير الخلفية والملابس","تكبير وتحسين الصورة"};
  final String[] ratios={"مربع 512×512","عمودي 512×768","أفقي 768×512"};
  public void onCreate(Bundle b){super.onCreate(b);
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
    root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(26),dp(18),dp(30));root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    scroll.addView(root);setContentView(scroll);
    TextView logo=label("✦  Free Image Studio",27,FG,true);root.addView(logo);
    root.addView(label("استوديو الصور • مولدات مجانية ومحلية",13,MUTED,false));
    blockHeader("وصف الصورة");prompt=new EditText(this);styleEdit(prompt,"صف المشهد، الأنمي، الإضاءة والألوان...");prompt.setMinLines(3);root.addView(prompt);
    blockHeader("اختر المولد");model=picker(models);root.addView(model);
    blockHeader("نوع العملية");mode=picker(modes);root.addView(mode);
    blockHeader("مقاس الصورة");ratio=picker(ratios);root.addView(ratio);
    blockHeader("الصورة المرجعية");Button upload=button("＋  اختيار صورة من الهاتف",SURFACE);root.addView(upload);
    selectedImage=label("لا توجد صورة مرفوعة",13,MUTED,false);root.addView(selectedImage);
    upload.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(i,120);});
    blockHeader("خادم VPS اختياري");endpoint=new EditText(this);styleEdit(endpoint,"https://your-vps-domain");endpoint.setSingleLine(true);
    endpoint.setText(getPreferences(0).getString("endpoint",""));root.addView(endpoint);
    root.addView(label("النماذج Animagine وSDXL وFLUX والتعديل والتكبير تحتاج خادم HTTPS مجهزًا بخدمة /generate. لا توجد مفاتيح مضمّنة في التطبيق.",12,MUTED,false));
    generate=button("✦  توليد الصورة",PURPLE);root.addView(generate);
    compare=button("⇄  مقارنة المولدات المتاحة",SURFACE);root.addView(compare);
    status=label("جاهز. Sana مجانية بمعدل محدود وحسب توفر الخدمة.",13,MUTED,false);root.addView(status);
    blockHeader("معرض الصور");
    gallery=new LinearLayout(this);gallery.setOrientation(1);root.addView(gallery);
    generate.setOnClickListener(v->start(false));
    compare.setOnClickListener(v->start(true));
  }
  int dp(int x){return (int)(getResources().getDisplayMetrics().density*x);}
  GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(15));return d;}
  TextView label(String txt,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(txt);t.setTextColor(color);t.setTextSize(size);t.setGravity(Gravity.RIGHT);t.setPadding(dp(8),dp(7),dp(8),dp(7));if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
  void blockHeader(String s){TextView t=label(s,16,FG,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);root.addView(t,p);}
  void styleEdit(EditText e,String hint){e.setHint(hint);e.setHintTextColor(MUTED);e.setTextColor(FG);e.setTextSize(15);e.setPadding(dp(14),dp(13),dp(14),dp(13));e.setBackground(bg(SURFACE));}
  Spinner picker(String[] values){Spinner s=new Spinner(this);ArrayAdapter<String> a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,values){public View getView(int position,View convert,android.view.ViewGroup parent){TextView t=label(getItem(position),15,FG,false);t.setBackground(bg(SURFACE));return t;}};s.setAdapter(a);return s;}
  Button button(String txt,int color){Button b=new Button(this);b.setAllCaps(false);b.setText(txt);b.setTextColor(FG);b.setTextSize(16);b.setBackground(bg(color));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(54));p.topMargin=dp(12);b.setLayoutParams(p);return b;}
  @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==120 && result==RESULT_OK && data!=null){try(InputStream in=getContentResolver().openInputStream(data.getData());ByteArrayOutputStream output=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))>0){output.write(b,0,n);if(output.size()>9*1024*1024)throw new Exception("الصورة أكبر من 9MB");}sourceImage=output.toByteArray();selectedImage.setText("✓ تم اختيار صورة ("+(sourceImage.length/1024)+" KB)");}catch(Exception e){selectedImage.setText("تعذّر فتح الصورة: "+e.getMessage());}}}
  void message(String s){main.post(()->status.setText(s));}
  void busy(boolean v){main.post(()->{generate.setEnabled(!v);compare.setEnabled(!v);});}
  void start(boolean comparison){
    String text=prompt.getText().toString().trim();int m=model.getSelectedItemPosition();int op=mode.getSelectedItemPosition();
    String host=endpoint.getText().toString().trim().replaceAll("/+$","");
    if(text.isEmpty() && op!=3){status.setText("اكتب وصف الصورة أولاً");return;}
    if(op!=0 && sourceImage==null){status.setText("اختر صورة من الهاتف أولاً");return;}
    if((m!=0||op!=0) && !host.startsWith("https://")){status.setText("هذه العملية تتطلب عنوان خادم HTTPS جاهز");return;}
    getPreferences(0).edit().putString("endpoint",host).apply();busy(true);message("يتم الاتصال بالمولد...");
    final int[] wh={512,512};if(ratio.getSelectedItemPosition()==1){wh[1]=768;}else if(ratio.getSelectedItemPosition()==2){wh[0]=768;}
    new Thread(()->{
      try {
        if(comparison && op==0){
          try {render(fetchSana(text,wh[0],wh[1]),"Sana • Pollinations");}catch(Exception e){message("Sana غير متاح: "+e.getMessage());}
          if(host.startsWith("https://")){try{render(fetchServer(host,text,m==0?1:m,op,wh[0],wh[1]),"VPS • "+models[m==0?1:m]);}catch(Exception e){message("VPS غير متاح: "+e.getMessage());}}
          else message("اكتملت المحاولة. للمقارنة بمحرك آخر أدخل خادم VPS.");
        } else if(m==0 && op==0){
          try{render(fetchSana(text,wh[0],wh[1]),"Sana • Pollinations");}
          catch(Exception first){if(host.startsWith("https://")){message("Sana غير متاح؛ التحويل إلى VPS...");render(fetchServer(host,text,4,0,wh[0],wh[1]),"VPS تلقائي");}
            else throw new Exception("المولد المجاني غير متاح: "+first.getMessage()+"؛ أدخل VPS للبديل");}
        }else render(fetchServer(host,text,m,op,wh[0],wh[1]),models[m]);
      }catch(Exception err){message("تعذر التوليد: "+err.getMessage());}finally{busy(false);}
    }).start();
  }
  Bitmap fetchSana(String p,int w,int h)throws Exception{
    String url="https://image.pollinations.ai/prompt/"+java.net.URLEncoder.encode(p,"UTF-8").replace("+","%20")+"?width="+w+"&height="+h+"&nologo=true";
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(18000);c.setReadTimeout(85000);c.setRequestProperty("User-Agent","FreeImageStudio/0.2");
    try{if(c.getResponseCode()!=200)throw new Exception("HTTP "+c.getResponseCode());String ct=c.getContentType();if(ct==null||!ct.startsWith("image/"))throw new Exception("الاستجابة ليست صورة");try(InputStream in=c.getInputStream()){Bitmap b=BitmapFactory.decodeStream(in);if(b==null)throw new Exception("صورة غير صالحة");return b;}}finally{c.disconnect();}
  }
  Bitmap fetchServer(String host,String p,int m,int op,int w,int h)throws Exception{
    HttpURLConnection c=(HttpURLConnection)new URL(host+"/generate").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(18000);c.setReadTimeout(180000);c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");
    JSONObject j=new JSONObject();j.put("prompt",p);j.put("model",m==1?"animagine-xl":m==2?"sdxl":m==3?"flux":"auto");j.put("operation",op==0?"generate":op==1?"edit":op==2?"replace":"upscale");j.put("width",w);j.put("height",h);if(sourceImage!=null&&op!=0)j.put("image_base64",Base64.encodeToString(sourceImage,Base64.NO_WRAP));
    try(OutputStream out=c.getOutputStream()){out.write(j.toString().getBytes("UTF-8"));}try{int code=c.getResponseCode();if(code!=200)throw new Exception("HTTP "+code);ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=c.getInputStream()){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){bytes.write(buf,0,n);if(bytes.size()>26*1024*1024)throw new Exception("الاستجابة كبيرة");}}
      JSONObject result=new JSONObject(bytes.toString("UTF-8"));byte[] raw=Base64.decode(result.getString("image_base64"),Base64.DEFAULT);Bitmap b=BitmapFactory.decodeByteArray(raw,0,raw.length);if(b==null)throw new Exception("صورة غير صالحة");return b;
    }finally{c.disconnect();}
  }
  void render(Bitmap bmp,String source){main.post(()->{lastBitmap=bmp;LinearLayout box=new LinearLayout(this);box.setPadding(dp(10),dp(10),dp(10),dp(10));box.setOrientation(1);box.setBackground(bg(SURFACE));
    LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);outer.topMargin=dp(12);gallery.addView(box,0,outer);
    box.addView(label(source,15,FG,true));ImageView im=new ImageView(this);im.setImageBitmap(bmp);im.setAdjustViewBounds(true);box.addView(im);
    Button save=button("↓  حفظ في المعرض",PURPLE);box.addView(save);save.setOnClickListener(v->{try{Uri uri=saveBmp(bmp);lastSaved=uri;Toast.makeText(this,"تم حفظ الصورة",Toast.LENGTH_SHORT).show();}catch(Exception ex){Toast.makeText(this,"فشل الحفظ: "+ex.getMessage(),Toast.LENGTH_LONG).show();}});
    Button share=button("↗  مشاركة",SURFACE);box.addView(share);share.setOnClickListener(v->{try{Uri uri=saveBmp(bmp);Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/png");i.putExtra(Intent.EXTRA_STREAM,uri);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"مشاركة الصورة"));}catch(Exception ex){Toast.makeText(this,"فشل المشاركة",Toast.LENGTH_SHORT).show();}});
    status.setText("✓ تم التوليد بواسطة "+source);
  });}
  Uri saveBmp(Bitmap bmp)throws Exception{ContentValues values=new ContentValues();values.put(MediaStore.Images.Media.DISPLAY_NAME,"FreeImageStudio_"+System.currentTimeMillis()+".png");values.put(MediaStore.Images.Media.MIME_TYPE,"image/png");if(Build.VERSION.SDK_INT>=29)values.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/FreeImageStudio");Uri uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new Exception("MediaStore failed");try(OutputStream out=getContentResolver().openOutputStream(uri)){if(!bmp.compress(Bitmap.CompressFormat.PNG,95,out))throw new Exception("PNG failed");}return uri;}
}
