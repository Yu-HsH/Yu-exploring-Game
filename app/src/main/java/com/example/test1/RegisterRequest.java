package com.example.test1;
import com.android.volley.AuthFailureError;
import com.android.volley.Response;
import com.android.volley.toolbox.StringRequest;

import java.util.HashMap;
import java.util.Map;
public class RegisterRequest extends StringRequest{
    //서버설정(php 파일 연동)
    final static private String URL = "http://roeehd2.dothome.co.kr/Register2.php";
    private Map<String, String> map;

    public RegisterRequest(String userID, String userPass, String userName,String nickname,String phone_num,Response.Listener<String> listener) {
        super(Method.POST, URL, listener, null);

        map = new HashMap<>();
        map.put("UserID", userID);
        map.put("UserPassword", userPass);
        map.put("UserName", userName);
        map.put("Nickname",nickname);
        map.put("Userphone",phone_num);
    }

    @Override
    protected Map<String, String>getParams() throws AuthFailureError {
        return map;
    }
}
