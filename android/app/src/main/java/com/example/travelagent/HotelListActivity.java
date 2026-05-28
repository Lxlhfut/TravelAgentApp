package com.example.travelagent;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.travelagent.adapter.HotelAdapter;
import com.example.travelagent.model.Hotel;
import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class HotelListActivity extends AppCompatActivity {

    private RecyclerView rvHotels;
    private ProgressBar progressBar;
    private ImageButton btnBack;
    private List<Hotel> hotelList = new ArrayList<>();
    private HotelAdapter adapter;
    private OkHttpClient client = new OkHttpClient();
    private String city;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hotel_list);

        rvHotels = findViewById(R.id.rv_hotels);
        progressBar = findViewById(R.id.progress_bar);
        btnBack = findViewById(R.id.btn_back);

        rvHotels.setLayoutManager(new LinearLayoutManager(this));
        adapter = new HotelAdapter(hotelList);
        rvHotels.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());

        city = getIntent().getStringExtra("city");
        if (city == null || city.trim().isEmpty()) {
            Toast.makeText(this, "未获取到城市信息", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadHotels(city.trim());
    }

    private void loadHotels(String city) {
        progressBar.setVisibility(View.VISIBLE);
        String url = "http://10.38.173.212:8000/hotels?city=" + city;

        Request request = new Request.Builder().url(url).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(HotelListActivity.this, "网络连接失败，请检查后端是否启动", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(HotelListActivity.this, "获取酒店信息失败，服务器返回错误", Toast.LENGTH_SHORT).show();
                    });
                    return;
                }
                try {
                    String body = response.body().string();
                    JSONObject json = new JSONObject(body);
                    JSONArray arr = json.getJSONArray("hotels");
                    List<Hotel> list = new ArrayList<>();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        Hotel h = new Hotel();
                        h.name = obj.optString("name");
                        h.address = obj.optString("address");
                        h.location = obj.optString("location");
                        list.add(h);
                    }
                    runOnUiThread(() -> {
                        hotelList.clear();
                        hotelList.addAll(list);
                        adapter.notifyDataSetChanged();
                        progressBar.setVisibility(View.GONE);
                        if (list.isEmpty()) {
                            Toast.makeText(HotelListActivity.this, "未找到酒店信息", Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(HotelListActivity.this, "数据解析错误", Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }
}