package com.lenovo.detect;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.annotation.Nullable;

/**
 * desc   :
 * date   : 2025/12/26
 *
 * @author SitByMe
 */
public class FirstActivity extends Activity {

  @Override
  protected void onCreate(@Nullable Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_first);

    Button btnEnter = findViewById(R.id.btn_enter);
    btnEnter.setOnClickListener(view -> startActivity(new Intent(FirstActivity.this, MainActivity.class)));
  }
}
