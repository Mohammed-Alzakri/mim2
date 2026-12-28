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
  EditText prompt, endpoint, apiKey, hfKey, hfModel;
  Spinner model, mode, ratio, quality;
  TextView status, selectedImage;
  Button generate, compare;
  byte[] sourceImage=null;
  Bitmap lastBitmap;
  Uri lastSaved;
  final String[] models={"تلقائي: المجاني ثم المحركات المصرح بها","Sana - Pollinations Classic (محدود بلا مفتاح)","Pollinations API - يحتاج مفتاح","Hugging Face - يحتاج رصيدًا ورمزًا","Animagine XL - VPS","SDXL - VPS","FLUX - VPS","نموذج تلقائي - VPS","Animagine XL 4.0 Zero • أنمي • VPS","FLUX.2 klein 4B • واقعي وتعديل • VPS","Qwen Image 2512 • تفاصيل ونصوص • VPS","Stable Diffusion 3.5 Medium • VPS","Z-Image Turbo • صور سريعة • VPS"};
  final String[] modes={"إنشاء صورة","تعديل الصورة المرفوعة","تغيير الخلفية والملابس","تكبير وتحسين الصورة"};
  final String[] ratios={"مربع 512×512","عمودي 512×768","أفقي 768×512","مربع 1024×1024","عمودي 1024×1536","أفقي 1536×1024"};
  final String[] qualities={"سريع - 20 خطوة","متوازن - 30 خطوة","عالي - 40 خطوة","أقصى جودة - 50 خطوة"};
  public void onCreate(Bundle b){super.onCreate(b);
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
    root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(26),dp(18),dp(30));root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    scroll.addView(root);setContentView(scroll);
    TextView logo=label("✦  Free Image Studio",27,FG,true);root.addView(logo);
    root.addView(label("استوديو الصور • مولدات مجانية ومحلية",13,MUTED,false));
    blockHeader("وصف الصورة");prompt=new EditText(this);styleEdit(prompt,"صف المشهد، الأنمي، الإضاءة والألوان...");prompt.setMinLines(3);root.addView(prompt);
    blockHeader("اختر المولد");model=picker(models);root.addView(model);
    blockHeader("نوع العملية");mode=picker(modes);root.addView(mode);
    blockHeader("مقاس الصورة");ratio=picker(ratios);root.addView(ratio);ratio.setSelection(3);
    blockHeader("مستوى الجودة • للمحركات المحلية");quality=picker(qualities);root.addView(quality);quality.setSelection(2);
    blockHeader("الصورة المرجعية");Button upload=button("＋  اختيار صورة من الهاتف",SURFACE);root.addView(upload);
    selectedImage=label("لا توجد صورة مرفوعة",13,MUTED,false);root.addView(selectedImage);
    upload.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");startActivityForResult(i,120);});
    blockHeader("مفتاح Pollinations (اختياري)");apiKey=new EditText(this);styleEdit(apiKey,"sk_... • لا يُحفظ المفتاح في التطبيق");apiKey.setSingleLine(true);apiKey.setInputType(129);root.addView(apiKey);
    blockHeader("رمز Hugging Face (اختياري)");hfKey=new EditText(this);styleEdit(hfKey,"hf_... • لا يُحفظ المفتاح في التطبيق");hfKey.setSingleLine(true);hfKey.setInputType(129);root.addView(hfKey);
    blockHeader("نموذج Hugging Face");hfModel=new EditText(this);styleEdit(hfModel,"مثال: black-forest-labs/FLUX.1-schnell");hfModel.setSingleLine(true);hfModel.setText("black-forest-labs/FLUX.1-schnell");root.addView(hfModel);
    blockHeader("خادم VPS اختياري");endpoint=new EditText(this);styleEdit(endpoint,"https://your-vps-domain");endpoint.setSingleLine(true);
    endpoint.setText(getPreferences(0).getString("endpoint",""));root.addView(endpoint);
    root.addView(label("مهم: لا توجد مفاتيح عامة مضمّنة. المحركات تحتاج رصيد حسابك أو VPS جاهزًا. لا تُحفظ مفاتيحك محليًا، وتُرسل فقط لمقدم الخدمة الذي تختاره عبر HTTPS. التعديل والتكبير يحتاجان VPS يدعم العملية.",12,MUTED,false));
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
    final String p=prompt.getText().toString().trim();
    final String host=endpoint.getText().toString().trim().replaceAll("/+$","");
    final String pollKey=apiKey.getText().toString().trim(),hugKey=hfKey.getText().toString().trim(),hugModel=hfModel.getText().toString().trim();
    final int m=model.getSelectedItemPosition(),op=mode.getSelectedItemPosition();
    if(p.isEmpty()&&op!=3){status.setText("اكتب وصف الصورة أولاً");return;}
    if(op!=0&&sourceImage==null){status.setText("اختر صورة للتعديل أو التكبير");return;}
    if(op!=0&&!host.startsWith("https://")){status.setText("تعديل الصور يحتاج خادم VPS يدعم العملية");return;}
    if(m==2&&!pollKey.startsWith("sk_")){status.setText("Pollinations: أدخل مفتاح sk_ صالحًا");return;}
    if(m==3&&(!hugKey.startsWith("hf_")||hugModel.isEmpty())){status.setText("Hugging Face: أدخل الرمز واسم النموذج");return;}
    if(m>=4&&!host.startsWith("https://")){status.setText("أدخل خادم VPS HTTPS صالحًا");return;}
    if(m==0&&op==0&&!host.startsWith("https://")&&pollKey.isEmpty()&&hugKey.isEmpty())message("التلقائي: تجربة Sana المجانية فقط. البقية تحتاج مفاتيح أو خادمًا.");
    getPreferences(0).edit().putString("endpoint",host).apply();busy(true);message("جارٍ اختبار المحرك وتنفيذ الطلب...");
    final int[] wh={512,512};int rr=ratio.getSelectedItemPosition();if(rr==1)wh[1]=768;else if(rr==2)wh[0]=768;else if(rr==3){wh[0]=1024;wh[1]=1024;}else if(rr==4){wh[0]=1024;wh[1]=1536;}else if(rr==5){wh[0]=1536;wh[1]=1024;}
    new Thread(()->{try{
      if(comparison&&op==0){
        int success=0;String errors="";
        try{render(fetchSana(p,wh[0],wh[1]),"Sana Classic");success++;}catch(Exception e){errors+="Sana: "+e.getMessage()+"; ";}
        if(pollKey.startsWith("sk_")){try{render(fetchPollinations(p,wh[0],wh[1],pollKey),"Pollinations Auth");success++;}catch(Exception e){errors+="Pollinations: "+e.getMessage()+"; ";}}
        if(host.startsWith("https://")){try{render(fetchServer(host,p,7,0,wh[0],wh[1]),"VPS Auto");success++;}catch(Exception e){errors+="VPS: "+e.getMessage()+"; ";}}
        if(success==0)throw new Exception(errors.isEmpty()?"لا يوجد محرك جاهز":errors);
        message("نجحت "+success+" تجربة. "+errors);
      } else if(op!=0){render(fetchServer(host,p,m>=4?m:7,op,wh[0],wh[1]),"VPS • تعديل الصورة");}
      else if(m==1){render(fetchSana(p,wh[0],wh[1]),"Sana Classic");}
      else if(m==2){render(fetchPollinations(p,wh[0],wh[1],pollKey),"Pollinations Auth");}
      else if(m==3){render(fetchHuggingFace(p,hugKey,hugModel),"Hugging Face");}
      else if(m>=4){render(fetchServer(host,p,m,op,wh[0],wh[1]),"VPS");}
      else {
        String failures="";
        try{render(fetchSana(p,wh[0],wh[1]),"Sana Classic");}
        catch(Exception e){failures="Sana: "+e.getMessage();boolean ok=false;
          if(pollKey.startsWith("sk_"))try{render(fetchPollinations(p,wh[0],wh[1],pollKey),"Pollinations Auth");ok=true;}catch(Exception ignored){failures+="; Pollinations: "+ignored.getMessage();}
          if(!ok&&host.startsWith("https://"))try{render(fetchServer(host,p,7,0,wh[0],wh[1]),"VPS Auto");ok=true;}catch(Exception ignored){failures+="; VPS: "+ignored.getMessage();}
          if(!ok&&hugKey.startsWith("hf_"))try{render(fetchHuggingFace(p,hugKey,hugModel),"Hugging Face");ok=true;}catch(Exception ignored){failures+="; HF: "+ignored.getMessage();}
          if(!ok)throw new Exception(failures);
        }
      }
    }catch(Exception e){message("تعذر التوليد: "+e.getMessage());}finally{busy(false);}}).start();
  }
  Bitmap fetchPollinations(String p,int w,int h,String key)throws Exception{
    String url="https://gen.pollinations.ai/image/"+java.net.URLEncoder.encode(p,"UTF-8").replace("+","%20")+"?width="+w+"&height="+h;
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(16000);c.setReadTimeout(120000);
    c.setRequestProperty("Authorization","Bearer "+key);return readBinaryImage(c);
  }
  Bitmap fetchHuggingFace(String p,String key,String modelId)throws Exception{
    if(!modelId.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+"))throw new Exception("اسم النموذج غير صالح");
    URL url=new URL("https://router.huggingface.co/hf-inference/models/"+modelId);
    HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setRequestMethod("POST");c.setConnectTimeout(16000);c.setReadTimeout(180000);c.setDoOutput(true);
    c.setRequestProperty("Authorization","Bearer "+key);c.setRequestProperty("Content-Type","application/json");
    JSONObject j=new JSONObject();j.put("inputs",p);
    try(OutputStream out=c.getOutputStream()){out.write(j.toString().getBytes("UTF-8"));}
    return readBinaryImage(c);
  }
  Bitmap readBinaryImage(HttpURLConnection c)throws Exception{
    try{int code=c.getResponseCode();if(code!=200)throw new Exception("HTTP "+code+" (تحقق من الرصيد والمفتاح ودعم النموذج)");
      String ct=c.getContentType();if(ct==null||!ct.startsWith("image/"))throw new Exception("الاستجابة ليست صورة: "+ct);
      try(InputStream in=c.getInputStream()){Bitmap b=BitmapFactory.decodeStream(in);if(b==null)throw new Exception("صورة غير صالحة");return b;}
    }finally{c.disconnect();}
  }
  Bitmap fetchSana(String p,int w,int h)throws Exception{
    String url="https://image.pollinations.ai/prompt/"+java.net.URLEncoder.encode(p,"UTF-8").replace("+","%20")+"?width="+w+"&height="+h+"&nologo=true";
    HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(18000);c.setReadTimeout(85000);c.setRequestProperty("User-Agent","FreeImageStudio/0.2");
    try{if(c.getResponseCode()!=200)throw new Exception("HTTP "+c.getResponseCode());String ct=c.getContentType();if(ct==null||!ct.startsWith("image/"))throw new Exception("الاستجابة ليست صورة");try(InputStream in=c.getInputStream()){Bitmap b=BitmapFactory.decodeStream(in);if(b==null)throw new Exception("صورة غير صالحة");return b;}}finally{c.disconnect();}
  }
  Bitmap fetchServer(String host,String p,int m,int op,int w,int h)throws Exception{
    HttpURLConnection c=(HttpURLConnection)new URL(host+"/generate").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(18000);c.setReadTimeout(180000);c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=utf-8");
    JSONObject j=new JSONObject();j.put("prompt",p);String[] ids={"auto","sana","pollinations","huggingface","animagine-xl","sdxl","flux","auto","cagliostrolab/animagine-xl-4.0-zero","black-forest-labs/FLUX.2-klein-4B","Qwen/Qwen-Image-2512","stabilityai/stable-diffusion-3.5-medium","Tongyi-MAI/Z-Image-Turbo"};
    j.put("model",ids[m>=0&&m<ids.length?m:0]);j.put("steps",new int[]{20,30,40,50}[quality.getSelectedItemPosition()]);j.put("quality",quality.getSelectedItemPosition()==3?"ultra":quality.getSelectedItemPosition()==2?"high":"standard");j.put("negative_prompt","low resolution, blurry, low detail, jpeg artifacts, deformed, oversaturated");j.put("operation",op==0?"generate":op==1?"edit":op==2?"replace":"upscale");j.put("width",w);j.put("height",h);if(sourceImage!=null&&op!=0)j.put("image_base64",Base64.encodeToString(sourceImage,Base64.NO_WRAP));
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
