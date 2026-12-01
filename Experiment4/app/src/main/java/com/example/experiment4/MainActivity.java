package com.example.experiment4;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        findViewById(R.id.btn_photo).setOnClickListener(v ->
                startActivity(new Intent(this, PhotoPickerActivity.class)));
        findViewById(R.id.btn_toolbox).setOnClickListener(v ->
                startActivity(new Intent(this, IntentToolboxActivity.class)));
    }
}
