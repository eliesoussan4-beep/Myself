package fr.elie.monquotidien;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        registerPlugin(WidgetPont.class);   // le pont entre Mon quotidien (la page) et les widgets
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
    }
}
