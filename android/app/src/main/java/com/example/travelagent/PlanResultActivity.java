package com.example.travelagent;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.example.travelagent.adapter.DayPlanAdapter;
import com.example.travelagent.model.DayPlan;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class PlanResultActivity extends AppCompatActivity {

    private ViewPager2 viewPager;
    private TabLayout tabLayout;
    private FloatingActionButton fabMap;
    private Button btnShare, btnHotel, btnFavorite;
    private List<DayPlan> dayPlans = new ArrayList<>();
    private List<DayPlan.Item> allMapItems = new ArrayList<>();
    private String rawText = "";
    private String destination = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_plan_result);

        viewPager = findViewById(R.id.view_pager);
        tabLayout = findViewById(R.id.tab_layout);
        fabMap = findViewById(R.id.fab_map);
        btnShare = findViewById(R.id.btn_share);
        btnHotel = findViewById(R.id.btn_hotel);
        btnFavorite = findViewById(R.id.btn_favorite);

        String planJson = getIntent().getStringExtra("plan_json");
        destination = getIntent().getStringExtra("destination");
        if (destination == null) destination = "";

        if (planJson == null) {
            finish();
            return;
        }

        try {
            JSONObject root = new JSONObject(planJson);
            rawText = root.optString("raw_text", "");
            JSONArray daysArray = root.optJSONArray("days");
            if (daysArray != null) {
                for (int i = 0; i < daysArray.length(); i++) {
                    JSONObject dayObj = daysArray.getJSONObject(i);
                    DayPlan dp = new DayPlan();
                    dp.day = dayObj.getInt("day");
                    dp.date = dayObj.optString("date", "");
                    dp.items = new ArrayList<>();
                    JSONArray itemsArr = dayObj.getJSONArray("items");
                    for (int j = 0; j < itemsArr.length(); j++) {
                        JSONObject itemObj = itemsArr.getJSONObject(j);
                        DayPlan.Item item = new DayPlan.Item();
                        item.time = itemObj.optString("time");
                        item.type = itemObj.optString("type");
                        item.title = itemObj.optString("title");
                        item.description = itemObj.optString("description");
                        item.location = itemObj.optString("location");
                        item.longitude = itemObj.optDouble("longitude");
                        item.latitude = itemObj.optDouble("latitude");
                        dp.items.add(item);
                        if (item.longitude != 0 || item.latitude != 0) {
                            allMapItems.add(item);
                        }
                    }
                    dayPlans.add(dp);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (rawText.isEmpty()) {
                Toast.makeText(this, "行程数据解析失败", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
        }

        if (dayPlans.isEmpty() && rawText.isEmpty()) {
            finish();
            return;
        }

        if (!dayPlans.isEmpty()) {
            viewPager.setAdapter(new DayFragmentAdapter(this, dayPlans));
            new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
                tab.setText("第" + dayPlans.get(position).day + "天");
            }).attach();
        }

        // 地图按钮
        fabMap.setOnClickListener(v -> {
            if (allMapItems.isEmpty()) {
                Toast.makeText(this, "无有效坐标，无法显示地图", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(PlanResultActivity.this, MapActivity.class);
            double[] lats = new double[allMapItems.size()];
            double[] lngs = new double[allMapItems.size()];
            String[] titles = new String[allMapItems.size()];
            for (int i = 0; i < allMapItems.size(); i++) {
                lats[i] = allMapItems.get(i).latitude;
                lngs[i] = allMapItems.get(i).longitude;
                titles[i] = allMapItems.get(i).title;
            }
            intent.putExtra("lats", lats);
            intent.putExtra("lngs", lngs);
            intent.putExtra("titles", titles);
            startActivity(intent);
        });

        // 酒店按钮
        btnHotel.setOnClickListener(v -> {
            if (destination == null || destination.trim().isEmpty()) {
                Toast.makeText(PlanResultActivity.this, "目的地信息缺失", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent hotelIntent = new Intent(PlanResultActivity.this, HotelListActivity.class);
            hotelIntent.putExtra("city", destination.trim());
            startActivity(hotelIntent);
        });

        // 分享按钮
        btnShare.setOnClickListener(v -> {
            String shareContent;
            if (!rawText.isEmpty()) {
                shareContent = rawText;
            } else {
                StringBuilder sb = new StringBuilder("我的旅行计划：\n\n");
                for (DayPlan dp : dayPlans) {
                    sb.append("第").append(dp.day).append("天（").append(dp.date).append("）\n");
                    for (DayPlan.Item item : dp.items) {
                        sb.append("【").append(item.time).append("】").append(item.title).append("\n");
                        sb.append(item.description).append("\n\n");
                    }
                }
                shareContent = sb.toString();
            }
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareContent);
            startActivity(Intent.createChooser(shareIntent, "分享行程"));
        });

        // 收藏按钮
        btnFavorite.setOnClickListener(v -> {
            FavoritesManager fm = new FavoritesManager(PlanResultActivity.this);
            FavoritesManager.FavoriteItem item = new FavoritesManager.FavoriteItem();
            item.destination = destination;
            item.days = dayPlans.size();
            item.date = dayPlans.isEmpty() ? "" : dayPlans.get(0).date;
            item.planJson = planJson;
            item.timestamp = System.currentTimeMillis();
            fm.addFavorite(item);
            Toast.makeText(this, "已收藏", Toast.LENGTH_SHORT).show();
        });
    }

    // ... 内部类 DayFragmentAdapter 和 DayFragment 保持不变，同上个版本
    private static class DayFragmentAdapter extends FragmentStateAdapter {
        private List<DayPlan> days;
        public DayFragmentAdapter(FragmentActivity fa, List<DayPlan> days) {
            super(fa);
            this.days = days;
        }
        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return DayFragment.newInstance(days.get(position).items);
        }
        @Override
        public int getItemCount() { return days.size(); }
    }

    public static class DayFragment extends Fragment {
        private List<DayPlan.Item> items;
        static DayFragment newInstance(List<DayPlan.Item> items) {
            DayFragment f = new DayFragment();
            Bundle args = new Bundle();
            args.putSerializable("items", (java.io.Serializable) items);
            f.setArguments(args);
            return f;
        }
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
            View view = inflater.inflate(R.layout.day_page, container, false);
            RecyclerView rv = view.findViewById(R.id.rv_day_items);
            rv.setLayoutManager(new LinearLayoutManager(getContext()));
            //noinspection unchecked
            List<DayPlan.Item> items = (List<DayPlan.Item>) getArguments().getSerializable("items");
            rv.setAdapter(new DayPlanAdapter(items));
            return view;
        }
    }
}