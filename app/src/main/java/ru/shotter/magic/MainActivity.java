package ru.shotter.magic;
import android.app.Activity;
import android.speech.*;
import java.util.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.hardware.camera2.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
public class MainActivity extends Activity {
 CameraManager camera; String id; boolean lit=false, available=false; TextView status; Button toggle; MagicView art; Handler handler=new Handler(Looper.getMainLooper());
 final CameraManager.TorchCallback callback=new CameraManager.TorchCallback(){
  @Override public void onTorchModeChanged(String cameraId, boolean enabled){if(cameraId.equals(id)){lit=enabled;available=true;refresh();}}
  @Override public void onTorchModeUnavailable(String cameraId){if(cameraId.equals(id)){available=false;lit=false;refresh();}}
 };
 @Override public void onCreate(Bundle b){super.onCreate(b); camera=getSystemService(CameraManager.class);
 LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);root.setPadding(24,24,24,24);root.setBackgroundColor(0xff10182b);
 TextView title=new TextView(this);title.setText("Гарри шОТТЕРА");title.setTextSize(28);title.setTextColor(0xffe6cc91);title.setGravity(Gravity.CENTER);root.addView(title);
 TextView sub=new TextView(this);sub.setText("MAGIC FLASHLIGHT · 1.0 BETA");sub.setTextColor(0xffb99b60);root.addView(sub);
 art=new MagicView(this);root.addView(art,new LinearLayout.LayoutParams(-1,0,1));art.setContentDescription("Волшебная палочка");
 status=new TextView(this);status.setTextSize(22);status.setTextColor(0xffe6cc91);root.addView(status);
 toggle=new Button(this);root.addView(toggle,new LinearLayout.LayoutParams(-1,-2));toggle.setOnClickListener(v->switchTorch());
 Button voice=new Button(this);voice.setText("Произнести заклинание");root.addView(voice);voice.setOnClickListener(v->listen(false)); Button settings=new Button(this);settings.setText("Настроить заклинания");root.addView(settings);settings.setOnClickListener(v->configure());
 TextView note=new TextView(this);note.setText("Нажмите кнопку и произнесите Люмос или Нокс.");note.setGravity(Gravity.CENTER);note.setTextColor(0xffb8beca);root.addView(note);
 Button bg=new Button(this);bg.setText("Включить фоновый режим");root.addView(bg);bg.setOnClickListener(v->{stopVoice();if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},3);return;}startBackground();});
 Button stop=new Button(this);stop.setText("Остановить фоновый режим");root.addView(stop);stop.setOnClickListener(v->stopService(new Intent(this,VoiceService.class)));
 Button sound=new Button(this);sound.setText("Выбрать звук Люмос");root.addView(sound);sound.setOnClickListener(v->{Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT);pick.setType("audio/*");pick.addCategory(Intent.CATEGORY_OPENABLE);pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(pick,4);});
 setContentView(root);
 try{for(String c:camera.getCameraIdList()){CameraCharacteristics x=camera.getCameraCharacteristics(c);if(Boolean.TRUE.equals(x.get(CameraCharacteristics.FLASH_INFO_AVAILABLE)) && Integer.valueOf(CameraCharacteristics.LENS_FACING_BACK).equals(x.get(CameraCharacteristics.LENS_FACING))){id=c;break;}}if(id!=null)camera.registerTorchCallback(callback,handler);}catch(Exception e){Toast.makeText(this,"Камера недоступна",Toast.LENGTH_LONG).show();}refresh(); }
 void refresh(){status.setText(id==null?"Вспышка не найдена":!available?"Вспышка недоступна":lit?"LUMOS · Свет включён":"NOX · Свет выключен");toggle.setText(lit?"Погасить свет":"Зажечь свет");toggle.setEnabled(id!=null&&available);art.invalidate();}
 void switchTorch(){setLight(!lit);}
 void setLight(boolean desired){pendingLight=desired;if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.CAMERA},1);return;}try{camera.setTorchMode(id,desired);if(desired&&!lit)playSound();}catch(Exception e){Toast.makeText(this,"Не удалось переключить вспышку",Toast.LENGTH_SHORT).show();}}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==1&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)setLight(pendingLight);if(r==2&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)listen(training);if(r==3&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startBackground(); }
 boolean pendingLight, training; SpeechRecognizer recognizer;
 String command(boolean on){return getPreferences(0).getString(on?"on":"off",on?"Люмос":"Нокс");}
 String norm(String s){return s.toLowerCase(Locale.ROOT).replace('ё','е').replaceAll("[^\\p{L}\\p{N} ]","").trim().replaceAll(" +"," ");}
 void configure(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);EditText a=new EditText(this),b=new EditText(this);a.setHint("Включение");b.setHint("Выключение");a.setText(command(true));b.setText(command(false));l.addView(a);l.addView(b);new android.app.AlertDialog.Builder(this).setTitle("Заклинания").setView(l).setPositiveButton("Сохранить",(d,w)->{String x=a.getText().toString(),y=b.getText().toString();if(norm(x).isEmpty()||norm(y).isEmpty()||norm(x).equals(norm(y))){Toast.makeText(this,"Нужны две разные команды",0).show();return;}getPreferences(0).edit().putString("on",x).putString("off",y).apply();}).setNeutralButton("Записать голосом",(d,w)->listen(true)).setNegativeButton("Отмена",null).show();}
 void listen(boolean train){stopService(new Intent(this,VoiceService.class));startVoice(train,SpeechRecognizer.isOnDeviceRecognitionAvailable(this));}
 void startVoice(boolean train,boolean local){training=train;if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},2);return;}stopVoice();try{recognizer=local?SpeechRecognizer.createOnDeviceSpeechRecognizer(this):SpeechRecognizer.createSpeechRecognizer(this);final SpeechRecognizer session=recognizer;recognizer.setRecognitionListener(new RecognitionListener(){
 public void onReadyForSpeech(Bundle b){status.setText("Слушаю…");} public void onBeginningOfSpeech(){} public void onRmsChanged(float v){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){} public void onPartialResults(Bundle b){} public void onEvent(int e,Bundle b){}
 public void onError(int e){refresh();if(local&&(e==12||e==13||e==5||e==4)){status.setText("Переключение распознавателя…");handler.post(()->{if(recognizer==session)startVoice(train,false);});return;}String msg=e==13||e==12?"Русский язык недоступен. Проверьте настройки распознавания речи":e==7||e==6?"Повторите заклинание":e==1||e==2?"Проверьте интернет": "Ошибка распознавания: "+e;Toast.makeText(MainActivity.this,msg,1).show();}
 public void onResults(Bundle b){refresh();ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a==null||a.isEmpty())return;String heard=a.get(0);if(train){new android.app.AlertDialog.Builder(MainActivity.this).setTitle("Распознано: "+heard).setItems(new String[]{"Команда включения","Команда выключения"},(d,i)->{if(norm(heard).isEmpty()||norm(heard).equals(norm(command(i!=0))))return;getPreferences(0).edit().putString(i==0?"on":"off",heard).apply();}).show();return;}if(norm(heard).equals(norm(command(true))))setLight(true);else if(norm(heard).equals(norm(command(false))))setLight(false);else Toast.makeText(MainActivity.this,"Неизвестное заклинание: "+heard,0).show();}
 });Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ru-RU");i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,local);recognizer.startListening(i);}catch(Exception e){refresh();if(local){startVoice(train,false);return;}Toast.makeText(this,"Распознавание недоступно",1).show();}}
 void startBackground(){try{startForegroundService(new Intent(this,VoiceService.class));Toast.makeText(this,"Фоновый режим включён",0).show();if(checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},5);}catch(Exception e){Toast.makeText(this,"Не удалось запустить фоновый режим",1).show();}}
 @Override protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==4&&result==RESULT_OK&&data!=null&&data.getData()!=null){try{getContentResolver().takePersistableUriPermission(data.getData(),Intent.FLAG_GRANT_READ_URI_PERMISSION);getPreferences(0).edit().putString("sound",data.getData().toString()).apply();Toast.makeText(this,"Звук сохранён",0).show();}catch(Exception e){Toast.makeText(this,"Не удалось сохранить звук",1).show();}}}
 android.media.MediaPlayer player;
 void playSound(){String uri=getPreferences(0).getString("sound","");if(uri.isEmpty())return;try{if(player!=null)player.release();player=android.media.MediaPlayer.create(this,android.net.Uri.parse(uri));if(player!=null)player.start();}catch(Exception e){}}
 void stopVoice(){if(recognizer!=null){recognizer.destroy();recognizer=null;}}
 @Override protected void onStop(){stopVoice();super.onStop();}
 @Override protected void onDestroy(){if(player!=null)player.release();stopVoice();camera.unregisterTorchCallback(callback);super.onDestroy();}
 class MagicView extends View { Paint p=new Paint(3);MagicView(Context c){super(c);} @Override protected void onDraw(Canvas c){super.onDraw(c);float s=Math.min(getWidth(),getHeight())/320f;c.save();c.translate(getWidth()/2f,getHeight()/2f);c.scale(s,s);if(lit){p.setShader(new RadialGradient(0,0,150,new int[]{0xffffe6a0,0x00e6cc91},null,Shader.TileMode.CLAMP));c.drawCircle(0,0,150,p);p.setShader(null);}p.setColor(0xffb99b60);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);for(int r:new int[]{125,115,91})c.drawCircle(0,0,r,p);for(int i=0;i<24;i++){c.save();c.rotate(i*15);c.drawLine(-4,-109,4,-101,p);c.drawLine(4,-109,-4,-101,p);c.restore();}p.setStyle(Paint.Style.FILL);c.rotate(36);p.setColor(0xffad8650);Path wand=new Path();wand.moveTo(0,-90);wand.lineTo(9,100);wand.lineTo(-9,100);wand.close();c.drawPath(wand,p);if(lit){p.setColor(0xfffff5cc);c.drawCircle(0,-90,10,p);}c.restore();}}
}
