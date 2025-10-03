package com.example.test1;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.util.Log;
import android.widget.TextView;

import com.naver.maps.geometry.LatLng;
import com.naver.maps.map.CameraUpdate;
import com.naver.maps.map.LocationTrackingMode;
import com.naver.maps.map.MapFragment;
import com.naver.maps.map.NaverMap;
import com.naver.maps.map.OnMapReadyCallback;
import com.naver.maps.map.overlay.Marker;
import com.naver.maps.map.util.FusedLocationSource;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.naver.maps.map.util.MarkerIcons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class InGameActivity extends AppCompatActivity implements OnMapReadyCallback {
    private FusedLocationSource locationSource;
    private NaverMap mNaverMap;
    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final String[] PERMISSIONS = {
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    };
    private double lat = 35.83256719732919;
    private double lon = 128.7572693468382;
    private static final String TAG = "InGameActivity";
    private String serverUrl = "http://roeehd2.dothome.co.kr/LandomLocation.php";
    private String scoreUrl = "http://roeehd2.dothome.co.kr/Scoring.php";
    private String rankUrl = "http://roeehd2.dothome.co.kr/Ranking.php";
    private String updateLocationUrl = "http://roeehd2.dothome.co.kr/UpdateLocation.php";
    private String getAllPlayerLocationsUrl = "http://roeehd2.dothome.co.kr/Allplayer.php";
    private RecyclerView recyclerView;
    private PlayerScoreAdapter adapter;
    private List<PlayerScore> playerScores;
    private int playerScore = 0;
    private TextView scoreTextView;
    private TextView timerTextView;
    private List<Marker> markers = new ArrayList<>();
    private Map<Integer, Marker> playerMarkers = new HashMap<>();
    private static final long GAME_DURATION = 5 * 60 * 1000; // 5 minutes in milliseconds
    private CountDownTimer gameTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.ingame);

        scoreTextView = findViewById(R.id.scoreTextView);
        timerTextView = findViewById(R.id.timerTextView);
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        playerScores = new ArrayList<>();
        adapter = new PlayerScoreAdapter(playerScores);
        recyclerView.setAdapter(adapter);
        updateScore();

        Intent intent = getIntent();
        FragmentManager fragmentManager = getSupportFragmentManager();
        MapFragment mapFragment = (MapFragment) fragmentManager.findFragmentById(R.id.map_fragment);
        if (mapFragment == null) {
            mapFragment = MapFragment.newInstance();
            fragmentManager.beginTransaction().add(R.id.map_fragment, mapFragment).commit();
        }
        mapFragment.getMapAsync(this);

        locationSource = new FusedLocationSource(this, PERMISSION_REQUEST_CODE);
        startGameTimer();
        startPlayerLocationsUpdate();
    }

    @Override
    public void onMapReady(@NonNull NaverMap naverMap) {
        mNaverMap = naverMap;
        mNaverMap.setLocationSource(locationSource);
        mNaverMap.setLocationTrackingMode(LocationTrackingMode.Follow);

        LatLng initialPosition = new LatLng(lat, lon);
        CameraUpdate cameraUpdate = CameraUpdate.scrollTo(initialPosition);
        naverMap.moveCamera(cameraUpdate);

        Marker userMarker = new Marker();
        userMarker.setPosition(new LatLng(lat, lon));
        userMarker.setMap(mNaverMap);
        userMarker.setCaptionText(getIntent().getStringExtra("userID"));

        mNaverMap.addOnLocationChangeListener(location -> {
            lat = location.getLatitude();
            lon = location.getLongitude();
            userMarker.setPosition(new LatLng(lat, lon));
            checkProximityToMarkers(location);
            updatePlayerLocation();
        });

        fetchRandomLocations();
        ActivityCompat.requestPermissions(this, PERMISSIONS, PERMISSION_REQUEST_CODE);
    }
    private void updatePlayerScoreList(String playerName, int playerScore) {
        PlayerScore playerScoreModel = new PlayerScore(playerName, playerScore);
        playerScores.add(playerScoreModel);
        adapter.notifyDataSetChanged();
    }
    private void fetchGameState() {
        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest stringRequest = new StringRequest(Request.Method.POST, "http://roeehd2.dothome.co.kr/Game.php",
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Log.d(TAG, "Game state response: " + response);
                        try {
                            JSONArray jsonArray = new JSONArray(response);
                            for (int i = 0; i < jsonArray.length(); i++) {
                                JSONObject jsonObject = jsonArray.getJSONObject(i);
                                double latitude = jsonObject.getDouble("latitude");
                                double longitude = jsonObject.getDouble("longitude");
                                addMarker(latitude, longitude);
                            }
                        } catch (JSONException e) {
                            Log.e(TAG, "JSON parsing error: " + e.getMessage());
                        }
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(TAG, "Error fetching game state: " + error.toString());
            }
        }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "get_state");
                return params;
            }
        };

        queue.add(stringRequest);
    }
    private void fetchRandomLocations() {
        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest stringRequest = new StringRequest(Request.Method.GET, serverUrl,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Log.d(TAG, "Server response: " + response);
                        try {
                            JSONArray jsonArray = new JSONArray(response);
                            for (int i = 0; i < jsonArray.length(); i++) {
                                JSONObject jsonObject = jsonArray.getJSONObject(i);
                                double latitude = jsonObject.getDouble("latitude");
                                double longitude = jsonObject.getDouble("longitude");
                                addMarker(latitude, longitude);
                            }
                        } catch (JSONException e) {
                            Log.e(TAG, "JSON parsing error: " + e.getMessage());
                        }
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(TAG, "Error fetching locations: " + error.toString());
            }
        });

        queue.add(stringRequest);
    }

    private void addMarker(double latitude, double longitude) {
        Log.d(TAG, "Adding marker at: " + latitude + ", " + longitude);
        Marker marker = new Marker();
        marker.setPosition(new LatLng(latitude, longitude));
        marker.setIcon(MarkerIcons.RED); // 장소 마커 스타일 설정
        marker.setMap(mNaverMap);
        markers.add(marker);
    }

    private void checkProximityToMarkers(Location currentLocation) {
        LatLng currentLatLng = new LatLng(currentLocation.getLatitude(), currentLocation.getLongitude());

        Iterator<Marker> iterator = markers.iterator();
        while (iterator.hasNext()) {
            Marker marker = iterator.next();
            LatLng markerPosition = marker.getPosition();
            float[] results = new float[1];
            Location.distanceBetween(currentLatLng.latitude, currentLatLng.longitude, markerPosition.latitude, markerPosition.longitude, results);
            if (results[0] < 50) {
                marker.setMap(null);
                iterator.remove();
                playerScore++;
                updateScore();
                savePlayerScore(getIntent().getStringExtra("userID"), playerScore); // 점수 업데이트 시마다 저장
                break;
            }
        }
    }

    private void updateScore() {
        scoreTextView.setText("점수: " + playerScore);
    }

    private void startGameTimer() {
        gameTimer = new CountDownTimer(GAME_DURATION, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int minutes = (int) (millisUntilFinished / 1000) / 60;
                int seconds = (int) (millisUntilFinished / 1000) % 60;
                timerTextView.setText(String.format("%02d:%02d", minutes, seconds));
            }

            @Override
            public void onFinish() {
                endGame();
            }
        }.start();
    }

    private void savePlayerScore(String playerId, int score) {
        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest stringRequest = new StringRequest(Request.Method.POST, scoreUrl,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Log.d(TAG, "Score saved: " + response);
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(TAG, "Error saving score: " + error.toString());
            }
        }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "save_score");
                params.put("player_id", playerId);
                params.put("score", String.valueOf(score));
                return params;
            }
        };

        queue.add(stringRequest);
    }

    private void fetchRanking() {
        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest stringRequest = new StringRequest(Request.Method.POST, rankUrl,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Log.d(TAG, "Ranking response: " + response);
                        try {
                            JSONArray jsonArray = new JSONArray(response);
                            StringBuilder rankingText = new StringBuilder("순위:\n");
                            for (int i = 0; i < jsonArray.length(); i++) {
                                JSONObject jsonObject = jsonArray.getJSONObject(i);
                                int playerId = jsonObject.getInt("player_id");
                                int score = jsonObject.getInt("score");
                                rankingText.append((i + 1)).append(". 플레이어 ").append(playerId).append(": ").append(score).append("\n");
                            }
                            showRankingDialog(rankingText.toString());
                        } catch (JSONException e) {
                            Log.e(TAG, "JSON parsing error: " + e.getMessage());
                        }
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(TAG, "Error fetching ranking: " + error.toString());
            }
        }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "get_ranking");
                return params;
            }
        };

        queue.add(stringRequest);
    }

    private void showRankingDialog(String rankingText) {
        new AlertDialog.Builder(this)
                .setTitle("게임 종료")
                .setMessage(rankingText)
                .setPositiveButton("확인", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        finish();
                    }
                })
                .show();
    }

    private void endGame() {
        gameTimer.cancel();
        savePlayerScore(getIntent().getStringExtra("userID"), playerScore);
        fetchRanking();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                mNaverMap.setLocationTrackingMode(LocationTrackingMode.Follow);
            }
        }
    }

    private void updatePlayerLocation() {
        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest stringRequest = new StringRequest(Request.Method.POST, updateLocationUrl,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Log.d(TAG, "Location updated: " + response);
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.e(TAG, "Error updating location: " + error.toString());
            }
        }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("player_id", getIntent().getStringExtra("userID"));
                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lon));
                return params;
            }
        };

        queue.add(stringRequest);
    }

    private void fetchAllPlayerLocations() {
        RequestQueue queue = Volley.newRequestQueue(this);
        StringRequest stringRequest = new StringRequest(Request.Method.GET, getAllPlayerLocationsUrl,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        Log.d(TAG, "All player locations: " + response);
                        try {
                            JSONArray jsonArray = new JSONArray(response);
                            for (int i = 0; i < jsonArray.length(); i++) {
                                JSONObject jsonObject = jsonArray.getJSONObject(i);
                                int playerId = jsonObject.getInt("player_id");
                                double latitude = jsonObject.getDouble("latitude");
                                double longitude = jsonObject.getDouble("longitude");
                                updateOrAddPlayerMarker(playerId, latitude, longitude);
                            }
                        } catch (JSONException e) {
                            Log.e(TAG, "JSON parsing error: " + e.getMessage());
                        }
                    }
                }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                if (error.networkResponse != null) {
                    Log.e(TAG, "Error fetching player locations: " + error.toString() +
                            ", HTTP status code: " + error.networkResponse.statusCode +
                            ", Response data: " + new String(error.networkResponse.data));
                } else {
                    Log.e(TAG, "Error fetching player locations: " + error.toString());
                }
            }
        });

        queue.add(stringRequest);
    }


    private void updateOrAddPlayerMarker(int playerId, double latitude, double longitude) {
        Marker marker = playerMarkers.get(playerId);
        if (marker == null) {
            marker = new Marker();
            marker.setPosition(new LatLng(latitude, longitude));
            marker.setCaptionText("Player " + playerId); // 유저 ID 표시
            marker.setIcon(MarkerIcons.BLACK); // 다른 유저 마커 스타일 설정
            marker.setMap(mNaverMap);
            playerMarkers.put(playerId, marker);
        } else {
            marker.setPosition(new LatLng(latitude, longitude));
        }
    }

    private void startPlayerLocationsUpdate() {
        final Handler handler = new Handler();
        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                fetchAllPlayerLocations();
                handler.postDelayed(this, 5000); // 5초마다 위치 업데이트
            }
        };
        handler.post(runnable);
    }
}
