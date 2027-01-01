package com.velmoria.autofarm;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    EditText ax, ay, px, py, attackMs, potionMs;
    TextView status;
    int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density); }
    EditText field(LinearLayout root, String label, String value) {
        TextView t=new TextView(this); t.setText(label); root.addView(t);
        EditText e=new EditText(this); e.setSingleLine(true); e.setText(value); e.setInputType(2); root.addView(e); return e;
    }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sc=new ScrollView(this);
        LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(dp(20),dp(24),dp(20),dp(20)); sc.addView(l);
        TextView title=new TextView(this); title.setText("VELMORIA AUTO FARM"); title.setTextSize(23); title.setGravity(Gravity.CENTER); l.addView(title);
        TextView note=new TextView(this); note.setText("Ekran koordinatları piksel değil, 0–1000 ölçeğindedir. Örn. x=900, y=800 ekranın sağ-altına yakındır. Oyunda saldırı ve pot düğmelerinin yerlerini gir."); l.addView(note);
        ax=field(l,"Saldırı X (0–1000)","900"); ay=field(l,"Saldırı Y (0–1000)","800");
        px=field(l,"HP pot X (0–1000)","800"); py=field(l,"HP pot Y (0–1000)","900");
        attackMs=field(l,"Saldırı aralığı (ms)","500"); potionMs=field(l,"Pot aralığı (ms)","10000");
        Button access=new Button(this); access.setText("Erişilebilirlik iznini aç"); l.addView(access);
        access.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button start=new Button(this); start.setText("FARM BAŞLAT"); l.addView(start);
        Button stop=new Button(this); stop.setText("DURDUR"); l.addView(stop);
        status=new TextView(this); status.setText("Durum: Hazır"); l.addView(status);
        start.setOnClickListener(v->{
            try {
                int aX=num(ax),aY=num(ay),hX=num(px),hY=num(py),aI=Math.max(150,num(attackMs)),pI=Math.max(1000,num(potionMs));
                if(FarmAccessibilityService.instance==null){status.setText("Önce erişilebilirlik servisini etkinleştir.");return;}
                FarmAccessibilityService.instance.startFarm(aX,aY,hX,hY,aI,pI);
                status.setText("Durum: Çalışıyor");
            } catch(Exception e){status.setText("Ayarları kontrol et.");}
        });
        stop.setOnClickListener(v->{if(FarmAccessibilityService.instance!=null)FarmAccessibilityService.instance.stopFarm();status.setText("Durum: Durduruldu");});
        setContentView(sc);
    }
    int num(EditText e){return Integer.parseInt(e.getText().toString().trim());}
}
