package com.example.warningrs.ui;

import android.os.Bundle;

import com.example.warningrs.R;

// HM-10: tela explicativa. O texto todo está no strings.xml
public class SobreActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        montarTela(R.layout.activity_sobre);
    }
}
