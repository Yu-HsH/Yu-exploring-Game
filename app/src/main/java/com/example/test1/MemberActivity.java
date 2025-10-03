package com.example.test1;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.android.volley.toolbox.Volley;
import com.android.volley.RequestQueue;
import org.json.JSONException;
import org.json.JSONObject;
import com.android.volley.Response;

public class MemberActivity extends AppCompatActivity {
    private EditText join_ID,join_Pass,join_name,join_nickname,join_phonenum,join_passchk;
    private Button idchkbtn,chkbtn;
    private AlertDialog dialog;
    private boolean validate = false;
    @Override
    protected void onCreate( Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.membership);
        join_ID=findViewById(R.id.Idtext);
        join_Pass=findViewById(R.id.passText);
        join_name=findViewById(R.id.Nametext);
        join_nickname=findViewById(R.id.nicktext);
        join_phonenum=findViewById(R.id.phonetext);
        join_passchk=findViewById(R.id.passchktext);
        idchkbtn=findViewById(R.id.idcheck);
        idchkbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String userID=join_ID.getText().toString();
                Log.d("MemberActivity", "UserID: " + userID);
                if(validate){
                    return;
                }
                if(userID.equals("")){
                    AlertDialog.Builder builder=new AlertDialog.Builder(MemberActivity.this);
                    dialog=builder.setMessage("아이디를 입력하세요.").setPositiveButton("확인",null).create();
                    dialog.show();
                    return;
                }
                Response.Listener<String> responseListener=new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Log.d("MemberActivity","Server Response: "+response);
                        try{
                            JSONObject jsonResponse=new JSONObject(response);
                            boolean success=jsonResponse.getBoolean("success");
                            Log.d("MemberActivity ", "success: " + success); // success 값을 로그로 출력
                            if(success){
                                Log.d("MemberActivity","ifsuccess "+success);
                                AlertDialog.Builder builder=new AlertDialog.Builder( MemberActivity.this );
                                dialog=builder.setMessage("사용할 수 있는 아이디입니다.")
                                        .setPositiveButton("확인",null)
                                        .create();
                                dialog.show();
                                join_ID.setEnabled(false);
                                validate=true;
                                idchkbtn.setText("확인");
                            }
                            else{
                                AlertDialog.Builder builder=new AlertDialog.Builder( MemberActivity.this );
                                dialog=builder.setMessage("사용할 수 없는 아이디입니다.")
                                        .setNegativeButton("확인",null)
                                        .create();
                                dialog.show();
                            }
                        }
                        catch (JSONException e){
                            e.printStackTrace();
                            Log.e("MemberActivity", "JSONException 발생: " + e.getMessage()); // 추가
                            Toast.makeText(getApplicationContext(), "서버 응답 처리 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show();
                        }
                    }
                };
                IdRegisterRequest idregister=new IdRegisterRequest(userID,responseListener);
                RequestQueue queue=Volley.newRequestQueue(MemberActivity.this);
                queue.add(idregister);
            }
        });

        chkbtn=findViewById(R.id.check_in);
        chkbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String userID=join_ID.getText().toString();
                final String userPass=join_Pass.getText().toString();
                String usname=join_name.getText().toString();
                String usnick=join_nickname.getText().toString();
                String uspnum=join_phonenum.getText().toString();
                final String uspsck=join_passchk.getText().toString();
                Response.Listener<String> responselistener=new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Log.d("MemberActivity", "가입 버튼 클릭됨 "+response);
                        try{
                            JSONObject jasonObject=new JSONObject(response);//Register2 php에 response
                            boolean success=jasonObject.getBoolean("success");//Register2 php에 sucess
                            Log.d("MemberActivity", "try 블록 실행됨 "+userPass+" "+uspsck);
                            if(userPass.equals(uspsck)) {
                                if (success) {//회원등록 성공한 경우
                                    Toast.makeText(getApplicationContext(), "회원 등록 성공", Toast.LENGTH_SHORT).show();
                                    Intent intent = new Intent(MemberActivity.this, LoginActivity.class);
                                    startActivity(intent);
                                }
                            }
                            else{//회원등록 실패한 경우
                                Log.d("MemberActivity","비밀번호 다름");
                                Toast.makeText(getApplicationContext(),"회원 등록 실패",Toast.LENGTH_SHORT).show();
                                return;
                            }
                        } catch(JSONException e){
                            e.printStackTrace();
                            Log.e("MemberActivity", "JSONException 발생: " + e.getMessage());
                            Toast.makeText(getApplicationContext(), "서버 응답 처리 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show();
                        }
                    }
                };
                RegisterRequest registerRequest=new RegisterRequest(userID,userPass,usname,usnick,uspnum,responselistener);
                RequestQueue queue= Volley.newRequestQueue(MemberActivity.this);
                queue.add(registerRequest);
            }
        });
    }
}
