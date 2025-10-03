package com.example.test1;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.toolbox.Volley;
import org.json.JSONException;
import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {
    private EditText et_id, et_pass;        //입력되는 문자들을 저장할 변수
    @Override
    protected void onCreate(Bundle savedInstanceState) {    //현재 레이아웃 실행 함수
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login); //login레이아웃을 보여준다.
        et_id = findViewById(R.id.checkId); //checkId박스에 들어가는 문자를 et_id변수에 저장
        et_pass = findViewById(R.id.checkpass); //checkpass에 들어가는 문자를 et_pass에 저장
        Button member = findViewById(R.id.member);  //레이아웃에 있는 member를 button변수에 저장
        Button access = findViewById(R.id.access);  //레이아웃에 있는 access를 button변수에 저장
        member.setOnClickListener(new View.OnClickListener() {  //member버튼 이벤트함수
            @Override
            public void onClick(View v) {   //클릭됬을때 일어나는 함수
                Intent mintent = new Intent(getApplicationContext(), MemberActivity.class); //레이아웃을 넘겨주는 새 intent변수를 만들고 memberactivity로 저장
                startActivity(mintent); //새 intent로 activity실행
            }
        });
        access.setOnClickListener(new View.OnClickListener() {  //access버튼 이벤트함수
            @Override
            public void onClick(View v) {   //클릭됬을때 일어나는 함수
                final String userID = et_id.getText().toString();   //et_id의 string문자를 userID변수에 저장
                String userPass = et_pass.getText().toString(); //같은 userPass에 et_pass문자값 저장
                Response.Listener<String> responseListener = new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {   //반응일어나는 함수
                        Log.d("LoginActivity", "서버응답 :" + response);
                        try {
                            JSONObject jsonObject = new JSONObject(response);
                            boolean success = jsonObject.getBoolean("success");
                            Log.d("LoginActivity", "Received JSON response: " + jsonObject.toString()); // 추가된 로그
                            if (success) {//로그인 성공한 경우
                                String userID = jsonObject.getString("userID");
                                String userPass = jsonObject.getString("userPassword");
                                Toast.makeText(getApplicationContext(), "로그인 성공", Toast.LENGTH_SHORT).show();
                                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                                intent.putExtra("log", "User");
                                intent.putExtra("userID", userID);
                                startActivity(intent);
                            } else {//로그인 실패한 경우
                                Toast.makeText(getApplicationContext(), "로그인 실패", Toast.LENGTH_SHORT).show();
                                return;
                            }
                        } catch (JSONException e) {
                            e.printStackTrace();
                            Log.e("LoginActivity", "JSONException 발생: " + e.getMessage());
                            Toast.makeText(LoginActivity.this, "에러", Toast.LENGTH_SHORT).show();
                        }
                    }
                };

                // Volley를 사용하여 LoginRequest를 생성하고 네트워크 요청을 보냅니다.
                LoginRequest loginRequest = new LoginRequest(userID, userPass, responseListener);
                RequestQueue queue = Volley.newRequestQueue(LoginActivity.this);
                queue.add(loginRequest);
            }
        });
    }
}
