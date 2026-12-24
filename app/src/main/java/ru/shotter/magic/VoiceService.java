package ru.shotter.magic;
import android.app.*;import android.content.*;import android.os.*;import android.speech.*;import android.hardware.camera2.*;import android.media.*;import java.util.*;
public class VoiceService extends Service {
 Handler h=new Handler(Looper.getMainLooper()); SpeechRecognizer sr; boolean active; PowerManager power; MediaPlayer player;
 final BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){tick();}};
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){super.onCreate();power=getSystemService(PowerManager.class);NotificationManager n=getSystemService(NotificationManager.class);n.createNotificationChannel(silentChannel());IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_BATTERY_CHANGED);registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);}
 public int onStartCommand(Intent i,int flags,int id){if(i!=null&&"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,VoiceService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);startForeground(7,new Notification.Builder(this,"voice_silent").setOnlyAlertOnce(true).setSilent(true).setOngoing(true).setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("Гарри шОТТЕРА").setContentText("Голосовой режим: только при включённом экране").addAction(new Notification.Action.Builder(null,"Остановить",stop).build()).build());active=true;tick();return START_NOT_STICKY;}
 NotificationChannel silentChannel(){NotificationChannel c=new NotificationChannel("voice_silent","Фоновое распознавание",NotificationManager.IMPORTANCE_LOW);c.setSound(null,null);c.enableVibration(false);return c;}
 int savedSystem=-1; AudioManager audio(){return getSystemService(AudioManager.class);}
 void quiet(){if(!getSharedPreferences("MainActivity",0).getBoolean("quietSystem",false)){restore();return;}if(savedSystem>=0)return;try{savedSystem=audio().getStreamVolume(AudioManager.STREAM_SYSTEM);audio().setStreamVolume(AudioManager.STREAM_SYSTEM,0,0);}catch(Exception e){savedSystem=-1;}}
 void restore(){if(savedSystem<0)return;try{if(audio().getStreamVolume(AudioManager.STREAM_SYSTEM)==0)audio().setStreamVolume(AudioManager.STREAM_SYSTEM,savedSystem,0);}catch(Exception e){}savedSystem=-1;}
 boolean allowed(){return active&&power.isInteractive()&&getSystemService(BatteryManager.class).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)>=15;}
 void tick(){h.removeCallbacks(retry);if(!allowed()){clear();restore();return;}quiet();if(sr==null)listen();}
 final Runnable retry=()->tick();
 void clear(){if(sr!=null){SpeechRecognizer old=sr;sr=null;old.destroy();}}
 void again(SpeechRecognizer s,long delay){if(sr!=s)return;clear();if(allowed())h.postDelayed(retry,delay);}
 void listen(){try{sr=SpeechRecognizer.createSpeechRecognizer(this);final SpeechRecognizer s=sr;s.setRecognitionListener(new RecognitionListener(){
 public void onReadyForSpeech(Bundle b){} public void onBeginningOfSpeech(){} public void onRmsChanged(float v){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){} public void onPartialResults(Bundle b){} public void onEvent(int e,Bundle b){}
 public void onError(int e){h.post(()->again(s,e==7||e==6?350:2000));}
 public void onResults(Bundle b){if(sr!=s||!allowed())return;ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(a!=null&&!a.isEmpty())apply(a.get(0));h.post(()->again(s,2400));}
 });Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"ru-RU");s.startListening(i);}catch(Exception e){clear();h.postDelayed(retry,3000);}}
 String norm(String s){return s.toLowerCase(Locale.ROOT).replace('ё','е').trim();}
 void apply(String word){android.content.SharedPreferences p=getSharedPreferences("MainActivity",0);String w=norm(word);boolean on=w.equals(norm(p.getString("on","Люмос")));if(!on&&!w.equals(norm(p.getString("off","Нокс"))))return;try{CameraManager c=getSystemService(CameraManager.class);for(String id:c.getCameraIdList()){CameraCharacteristics x=c.getCameraCharacteristics(id);if(Boolean.TRUE.equals(x.get(CameraCharacteristics.FLASH_INFO_AVAILABLE))&&Integer.valueOf(1).equals(x.get(CameraCharacteristics.LENS_FACING))){TorchFade.set(c,id,on,()->play(on));break;}}}catch(Exception e){}}
 void play(boolean on){String uri=getSharedPreferences("MainActivity",0).getString(on?"sound":"soundOff","");if(uri.isEmpty())return;try{if(player!=null)player.release();player=MediaPlayer.create(this,android.net.Uri.parse(uri));if(player!=null){float v=getSharedPreferences("MainActivity",0).getInt(on?"volumeOn":"volumeOff",100)/100f;player.setVolume(v,v);player.start();}}catch(Exception e){}}
 public void onDestroy(){active=false;h.removeCallbacksAndMessages(null);clear();restore();unregisterReceiver(receiver);if(player!=null)player.release();super.onDestroy();}
}