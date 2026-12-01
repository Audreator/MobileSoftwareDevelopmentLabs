package com.example.experiment4;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class IntentToolboxActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intent_toolbox);

        findViewById(R.id.btn_web).setOnClickListener(v ->
                launch(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://developer.android.google.cn"))));

        findViewById(R.id.btn_dial).setOnClickListener(v ->
                launch(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:10086"))));

        findViewById(R.id.btn_sms).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:10086"));
            intent.putExtra("sms_body", getString(R.string.sms_body));
            launch(intent);
        });

        findViewById(R.id.btn_map).setOnClickListener(v ->
                launch(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("geo:0,0?q=" + Uri.encode(getString(R.string.map_address))))));

        findViewById(R.id.btn_email).setOnClickListener(v -> {
            String uri = "mailto:" + getString(R.string.email_to)
                    + "?subject=" + Uri.encode(getString(R.string.email_subject))
                    + "&body=" + Uri.encode(getString(R.string.email_body));
            launch(new Intent(Intent.ACTION_SENDTO, Uri.parse(uri)));
        });

        findViewById(R.id.btn_share).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text));
            launch(Intent.createChooser(intent, getString(R.string.share_title)));
        });

        findViewById(R.id.btn_settings).setOnClickListener(v ->
                launch(new Intent(Settings.ACTION_SETTINGS)));
    }

    private void launch(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show();
        }
    }
}
