package com.tkofficial.javaandroid;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {

    private int actionCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView statusView = findViewById(R.id.tvStatus);
        TextInputEditText inputField = findViewById(R.id.etInput);
        MaterialButton actionButton = findViewById(R.id.btnAction);

        actionButton.setOnClickListener(v -> {
            actionCount++;
            String note = inputField.getText() != null ? inputField.getText().toString().trim() : "";
            String msg = note.isEmpty()
                    ? "TK Java Android action #" + actionCount + " executed"
                    : "Note #" + actionCount + ": " + note;
            statusView.setText(msg);
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        });
    }
}
