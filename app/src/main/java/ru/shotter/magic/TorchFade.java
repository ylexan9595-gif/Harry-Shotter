package ru.shotter.magic;
import android.hardware.camera2.*;import android.os.*;
final class TorchFade {
 static final Handler h=new Handler(Looper.getMainLooper());static int generation,level;
 static void set(CameraManager c,String id,boolean on,Runnable sound)throws CameraAccessException{
 Integer m=c.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);int max=m==null?1:m;int token=++generation;
 if(max<=1){c.setTorchMode(id,on);level=on?1:0;if(sound!=null)sound.run();return;}
 int from=level;int to=on?max:0;if(sound!=null&&from!=to)sound.run();
 int steps=Math.min(30,Math.max(1,Math.abs(to-from)));for(int j=1;j<=steps;j++){final int v=Math.round(from+(to-from)*j/(float)steps);h.postDelayed(()->{if(token!=generation)return;try{if(v==0)c.setTorchMode(id,false);else c.turnOnTorchWithStrengthLevel(id,v);level=v;}catch(Exception e){generation++;try{c.setTorchMode(id,on);level=on?max:0;}catch(Exception ignored){}}},on?(long)2140*(j-1)/Math.max(1,steps-1):(long)2140*j/steps);}
 }
}