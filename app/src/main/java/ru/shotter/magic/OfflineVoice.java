package ru.shotter.magic;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.StorageService;
import org.vosk.android.SpeechService;
import org.vosk.android.RecognitionListener;
import org.json.JSONObject;
class OfflineVoice {
 final MainActivity a; Model model; SpeechService service; int generation; boolean loading;
 OfflineVoice(MainActivity a){this.a=a;}
 void start(boolean train){stop();int token=generation;
 if(model!=null){record(train,token);return;}
 a.status.setText("Загрузка локальной модели…");
 StorageService.unpack(a,"model-ru","model-ru",m->{if(token!=generation){m.close();return;}model=m;record(train,token);},e->{if(token==generation)fail("Не удалось загрузить модель: "+e.getMessage());});}
 void record(boolean train,int token){try{
 Recognizer rec=new Recognizer(model,16000f);
 service=new SpeechService(rec,16000f);
 a.status.setText("Слушаю… (офлайн)");
 service.startListening(new RecognitionListener(){
 public void onPartialResult(String s){}
 public void onResult(String s){deliver(s);}
 public void onFinalResult(String s){deliver(s);}
 void deliver(String s){a.runOnUiThread(()->{if(token!=generation)return;String heard="";try{heard=new JSONObject(s).optString("text");}catch(Exception e){}if(heard.trim().isEmpty())return;stop();a.refresh();a.handleHeard(heard,train);});}
 public void onError(Exception e){a.runOnUiThread(()->{if(token==generation)fail("Ошибка микрофона: "+e.getMessage());});}
 public void onTimeout(){a.runOnUiThread(()->{if(token==generation)fail("Повторите заклинание");});}
 },10000);
 }catch(Exception e){fail("Ошибка локального распознавания: "+e.getMessage());}}
 void fail(String msg){stop();a.refresh();android.widget.Toast.makeText(a,msg,1).show();}
 void stop(){generation++;if(service!=null){service.stop();service.shutdown();service=null;}}
 void close(){stop();if(model!=null){model.close();model=null;}}
}
