package ru.shotter.magic;
import android.content.*;import android.os.*;import org.vosk.*;import org.vosk.android.*;import org.json.*;
final class LocalVoice {
 interface Listener {void heard(String text);default void diagnostic(String text,double confidence){}void error(String text);}
 final Context c; final Handler h=new Handler(Looper.getMainLooper());Model model;Recognizer rec;SpeechService service;int generation;boolean closed;
 LocalVoice(Context c){this.c=c.getApplicationContext();}
 boolean training; void start(Listener l){start(l,false);} void start(Listener l,boolean training){this.training=training;stop();if(closed)return;int token=generation;if(model!=null){record(token,l);return;}StorageService.unpack(c,"model-ru","model-ru",m->{if(closed||token!=generation){m.close();return;}model=m;record(token,l);},e->{if(token==generation)l.error(e.toString());});}
 void record(int token,Listener l){try{rec=new Recognizer(model,16000f);rec.setWords(true);service=new SpeechService(rec,16000f);service.startListening(new RecognitionListener(){
 public void onPartialResult(String s){} public void onResult(String s){deliver(s);}public void onFinalResult(String s){deliver(s);}
 void deliver(String s){h.post(()->{if(token!=generation)return;try{JSONObject obj=new JSONObject(s);String t=obj.optString("text");JSONArray a=obj.optJSONArray("result");double min=0;if(a!=null&&a.length()>0){min=1;for(int i=0;i<a.length();i++)min=Math.min(min,a.getJSONObject(i).optDouble("conf",0));}l.diagnostic(t,min);if(t.trim().isEmpty()||(!training&&min<0.75))return;l.heard(t);}catch(Exception e){}});}
 public void onError(Exception e){h.post(()->{if(token==generation)l.error(e.toString());});}public void onTimeout(){}
 });}catch(Exception e){stop();l.error(e.toString());}}
 void stop(){generation++;if(service!=null){service.stop();service.shutdown();service=null;}if(rec!=null){rec.close();rec=null;}}
 void close(){closed=true;stop();if(model!=null){model.close();model=null;}}
}