package com.example.test1;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

public class MakingActivity extends AppCompatActivity {
    private static final String TAG = "MakingActivity";
    private String serverAddress;
    private String userID;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.makingroom);

        Intent intent = getIntent();
        serverAddress = intent.getStringExtra("serverAddress");
        userID = intent.getStringExtra("userID");

        EditText roomNameEditText = findViewById(R.id.etRoomName);
        Button createRoomButton = findViewById(R.id.btnMakeRoom);

        createRoomButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String roomName = roomNameEditText.getText().toString();

                if (!roomName.isEmpty()) {
                    createRoom(serverAddress, roomName, userID);
                } else {
                    Toast.makeText(MakingActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void createRoom(String serverAddress, String roomName, String userID) {
        RequestQueue queue = Volley.newRequestQueue(this);
        String url = serverAddress + "/api/rooms";

        Log.d(TAG, "Creating room with URL: " + url);
        Log.d(TAG, "Request Body: {\"roomName\":\"" + roomName + "\", \"owner\":\"" + userID + "\"}");

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Intent intent=new Intent(MakingActivity.this,RoomActivity.class);
                        intent.putExtra("roomName",roomName);
                        intent.putExtra("serverAddress",serverAddress);
                        intent.putExtra("userID",userID);
                        intent.putExtra("ownerName",userID);
                        startActivity(intent);
                        Log.d(TAG, "Room created successfully: " + response);
                        Toast.makeText(MakingActivity.this, "Room created successfully", Toast.LENGTH_SHORT).show();
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(TAG, "Error creating room: " + error.toString());
                Toast.makeText(MakingActivity.this, "Failed to create room", Toast.LENGTH_SHORT).show();
            }
        }) {
            @Override
            public byte[] getBody() {
                String requestBody = String.format("{\"roomName\":\"%s\", \"owner\":\"%s\"}", roomName, userID);
                return requestBody.getBytes();
            }

            @Override
            public String getBodyContentType() {
                return "application/json";
            }
        };

        stringRequest.setRetryPolicy(new DefaultRetryPolicy(
                10000, // 타임아웃 시간 설정 (밀리초 단위)
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));

        queue.add(stringRequest);
    }
}
