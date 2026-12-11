package com.survey.report;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(SignalReaderPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
