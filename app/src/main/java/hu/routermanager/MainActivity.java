package hu.routermanager;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.util.Base64;

public class MainActivity extends Activity {
    private final int bg = Color.rgb(10, 15, 26), panel = Color.rgb(20, 29, 45);
    private final int accent = Color.rgb(87, 190, 255), muted = Color.rgb(151, 166, 188);
    private LinearLayout root, content;
    private String address = "http://192.168.100.1";
    private EditText hostInput, userInput, passInput;
    private TextView status;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        showDashboard();
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(1); return l; }
    private LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(0); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void pad(View v, int p) { v.setPadding(p,p,p,p); }
    private LinearLayout card() {
        LinearLayout c=column(); c.setPadding(18,16,18,16); c.setBackground(shape(panel,24));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.bottomMargin=12; c.setLayoutParams(lp); return c;
    }
    private void base(String subtitle) {
        root=column(); root.setBackgroundColor(bg); root.setPadding(20,24,20,12);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.addView(root);
        setContentView(scroll);
        root.addView(text("HUAWEI",13,accent,true));
        TextView title=text("Router Manager",29,Color.WHITE,true); root.addView(title);
        TextView sub=text(subtitle,14,muted,false); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2); sp.bottomMargin=22; root.addView(sub,sp);
    }
    private void showDashboard() {
        base("HG8147X6  •  Helyi hálózati felügyelet");
        LinearLayout c=card(); c.addView(text("ROUTER ÁLLAPOT",11,muted,true));
        c.addView(text("Nincs csatlakoztatva",22,Color.WHITE,true));
        TextView info=text("A router kezelőfelületét még nem vizsgáltuk meg. A funkciók bekötéséhez szükség lesz az otthoni hálózaton végzett protokoll-felderítésre.",14,muted,false);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2); ip.topMargin=8; c.addView(info,ip); root.addView(c);
        LinearLayout stats=row();
        stats.addView(statCard("LETÖLTÉS","— Mbps")); stats.addView(statCard("FELTÖLTÉS","— Mbps"));
        root.addView(stats);
        LinearLayout devices=card(); devices.addView(text("Csatlakoztatott eszközök",18,Color.WHITE,true));
        devices.addView(text("Az eszközlista a router API-jának azonosítása után lesz elérhető.",14,muted,false)); root.addView(devices);
        LinearLayout actions=card(); actions.addView(text("Gyorsműveletek",18,Color.WHITE,true));
        addButton(actions,"Router beállítása",v->showSettings());
        addButton(actions,"Eszközök",v->showDevices());
        addButton(actions,"Hálózati statisztikák",v->showStats());
        root.addView(actions);
        addButton(root,"Kapcsolat beállítása",v->showSettings());
        root.addView(text("0.1.0 • Előkészítő build • Nincs még routervezérlés",11,muted,false));
    }
    private View statCard(String label,String value) {
        LinearLayout c=card(); c.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        c.addView(text(label,10,muted,true)); c.addView(text(value,22,Color.WHITE,true)); return c;
    }
    private void addButton(LinearLayout parent,String label,View.OnClickListener listener) {
        Button b=new Button(this); b.setText(label); b.setTextColor(Color.WHITE); b.setAllCaps(false);
        b.setBackground(shape(Color.rgb(35,91,135),18)); b.setOnClickListener(listener);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=8; parent.addView(b,lp);
    }
    private EditText field(String hint,String value,boolean password) {
        EditText e=new EditText(this); e.setSingleLine(true); e.setText(value); e.setHint(hint); e.setTextColor(Color.WHITE); e.setHintTextColor(muted);
        e.setPadding(14,8,14,8); e.setBackground(shape(Color.rgb(30,42,61),14));
        if(password) e.setInputType(129); return e;
    }
    private void showSettings() {
        base("Kapcsolat és biztonság");
        LinearLayout c=card(); c.addView(text("Router címe",14,muted,true));
        hostInput=field("http://192.168.100.1",address,false); c.addView(hostInput);
        c.addView(text("Felhasználónév",14,muted,true)); userInput=field("Router felhasználónév",load("username"),false); c.addView(userInput);
        c.addView(text("Jelszó",14,muted,true)); passInput=field("Router jelszó",decrypt(load("secret")),true); c.addView(passInput);
        c.addView(text("A jelszó Android Keystore-alapú titkosítással, helyben tárolódik. Nem kerül a GitHubra.",12,muted,false));
        addButton(c,"Adatok mentése",v->{ address=hostInput.getText().toString().trim(); save("username",userInput.getText().toString()); save("secret",encrypt(passInput.getText().toString())); save("host",address); toast("Beállítások mentve ezen az eszközön."); });
        addButton(c,"Kapcsolat ellenőrzése",v->probe());
        status=text("A kapcsolat ellenőrzése csak a webes felület elérhetőségét vizsgálja, nem jelentkezik be.",13,muted,false); c.addView(status);
        root.addView(c); addButton(root,"Vissza a főoldalra",v->showDashboard());
    }
    private void probe() {
        address=hostInput.getText().toString().trim();
        status.setText("Ellenőrzés folyamatban…");
        new Thread(()->{
            String result;
            try {
                URL u=new URL(address); HttpURLConnection con=(HttpURLConnection)u.openConnection();
                con.setConnectTimeout(5000); con.setReadTimeout(5000); con.setRequestMethod("GET");
                int code=con.getResponseCode(); result="A webes felület válaszol. HTTP "+code+". A belépési/API protokoll még nincs azonosítva.";
                con.disconnect();
            } catch(Exception e) { result="Nem érhető el: "+e.getClass().getSimpleName()+" – "+e.getMessage(); }
            final String msg=result; runOnUiThread(()->status.setText(msg));
        }).start();
    }
    private void showDevices() {
        base("Hálózati kliensek");
        LinearLayout c=card(); c.addView(text("Eszközlista még nem érhető el",19,Color.WHITE,true));
        c.addView(text("A HG8147X6 firmware-ének klienslistázó és hozzáférés-vezérlő API-ját otthoni hálózaton kell feltérképezni. Addig nem jelenítünk meg kitalált eszközöket vagy forgalmi adatokat.",14,muted,false));
        root.addView(c); addButton(root,"Vissza",v->showDashboard());
    }
    private void showStats() {
        base("Forgalom és teljesítmény");
        LinearLayout c=card(); c.addView(text("Nincs mérési adat",20,Color.WHITE,true));
        c.addView(text("A valós idejű WAN/LAN számlálók és eszközönkénti sebességek csak akkor jeleníthetők meg, ha a router firmware-e hozzáférést biztosít ezekhez.",14,muted,false));
        root.addView(c); addButton(root,"Vissza",v->showDashboard());
    }
    private void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    private SharedPreferences prefs(){return getSharedPreferences("router",MODE_PRIVATE);}
    private String load(String k){return prefs().getString(k,"");}
    private void save(String k,String v){prefs().edit().putString(k,v).apply();}
    private SecretKey key() throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore"); ks.load(null);
        if(ks.containsAlias("router_key")) return (SecretKey)ks.getKey("router_key",null);
        KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder("router_key",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return kg.generateKey();
    }
    private String encrypt(String s){
        if(s.isEmpty())return "";
        try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE,key()); byte[] enc=c.doFinal(s.getBytes(StandardCharsets.UTF_8));
            byte[] iv=c.getIV(); byte[] all=new byte[iv.length+enc.length]; System.arraycopy(iv,0,all,0,iv.length); System.arraycopy(enc,0,all,iv.length,enc.length); return Base64.encodeToString(all,Base64.NO_WRAP);
        }catch(Exception e){return "";}
    }
    private String decrypt(String s){
        if(s.isEmpty())return "";
        try{byte[] all=Base64.decode(s,Base64.NO_WRAP); byte[] iv=new byte[12]; System.arraycopy(all,0,iv,0,12); byte[] enc=new byte[all.length-12]; System.arraycopy(all,12,enc,0,enc.length);
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,iv)); return new String(c.doFinal(enc),StandardCharsets.UTF_8);
        }catch(Exception e){return "";}
    }
}
