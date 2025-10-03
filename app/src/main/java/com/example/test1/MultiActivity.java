package com.example.test1;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;

import io.socket.client.IO;
import io.socket.client.Socket;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

public class MultiActivity extends AppCompatActivity {
    private static final String TAG = "MultiActivity";
    private Socket mSocket;
    private RecyclerView roomListView;
    private RoomAdapter roomAdapter;
    private List<String> roomList = new ArrayList<>();
    private String selectedRoom = null;
    private String userID;
    private String serverAddress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.multiserver);

        Intent intent = getIntent();
        userID = intent.getStringExtra("userID");
        serverAddress = intent.getStringExtra("serverAddress");

        try {
            mSocket = IO.socket(serverAddress);
        } catch (URISyntaxException e) {
            Log.e(TAG, "Socket URI error: " + e.getMessage());
        }

        roomListView = findViewById(R.id.roomlist);
        roomListView.setLayoutManager(new LinearLayoutManager(this));
        roomAdapter = new RoomAdapter(this, roomList);
        roomListView.setAdapter(roomAdapter);

        roomAdapter.setOnRoomClickListener(roomName -> {
            selectedRoom = roomName; // 선택된 방 이름 저장
        });

        Button makeRoomButton = findViewById(R.id.makeroom);
        Button joinRoomButton = findViewById(R.id.joinroom);

        makeRoomButton.setOnClickListener(v -> {
            Intent makingIntent = new Intent(getApplicationContext(), MakingActivity.class);
            makingIntent.putExtra("userID", userID);
            makingIntent.putExtra("serverAddress", serverAddress);
            startActivity(makingIntent);
        });

        joinRoomButton.setOnClickListener(v -> {
            if (selectedRoom != null) {
                mSocket.emit("joinRoom", selectedRoom, userID);
                Intent roomIntent = new Intent(getApplicationContext(), RoomActivity.class);
                roomIntent.putExtra("roomName", selectedRoom);
                roomIntent.putExtra("userID", userID); // 닉네임 추가
                roomIntent.putExtra("serverAddress", serverAddress);
                roomIntent.putExtra("ownerName","no owner");
                startActivity(roomIntent);
            } else {
                Log.d(TAG, "No room selected");
            }
        });

        mSocket.on("roomList", args -> {
            runOnUiThread(() -> {
                JSONArray jsonArray = (JSONArray) args[0];
                List<String> newRoomList = new ArrayList<>();
                for (int i = 0; i < jsonArray.length(); i++) {
                    try {
                        String room = jsonArray.getString(i);
                        newRoomList.add(room);
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                }
                roomList.clear();
                roomList.addAll(newRoomList);
                roomAdapter.notifyDataSetChanged();
            });
        });

        mSocket.on("roomCreated", roomCreatedArgs -> {
            runOnUiThread(() -> {
                String newRoom = (String) roomCreatedArgs[0];
                roomList.add(newRoom);
                roomAdapter.notifyDataSetChanged();
            });
        });

        mSocket.connect();
        mSocket.emit("getRooms");
    }
}
