package com.umbrellashare.app;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class WeatherFragment extends Fragment {

    private TextView tvTemperature, tvCondition, tvAdvice;
    private final OkHttpClient client = new OkHttpClient();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_weather, container, false);

        tvTemperature = view.findViewById(R.id.tvTemperature);
        tvCondition = view.findViewById(R.id.tvCondition);
        tvAdvice = view.findViewById(R.id.tvAdvice);
        Button btnRefresh = view.findViewById(R.id.btnRefreshWeather);

        fetchWeather();

        btnRefresh.setOnClickListener(v -> fetchWeather());

        return view;
    }

    private void fetchWeather() {
        Request request = new Request.Builder()
                .url(NetworkConfig.WEATHER_RECOMMEND_URL) // Use the same endpoint as HomeFragment
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        Toast.makeText(getContext(), "Backend Offline. Showing default weather.", Toast.LENGTH_SHORT).show();
                        updateWeatherUI(28, "Sunny", "It's a beautiful day! No umbrella needed.");
                    });
                }
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        final String rawJson = response.body().string();
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                try {
                                    JSONObject obj = new JSONObject(rawJson);
                                    updateWeatherUI(
                                            obj.optInt("temp"),
                                            obj.optString("condition"),
                                            obj.optString("recommendation")
                                    );
                                } catch (Exception e) {
                                    updateWeatherUI(28, "Sunny", "Enjoy the sun!");
                                }
                            });
                        }
                    }
                }
            }
        });
    }

    private void updateWeatherUI(int temp, String condition, String advice) {
        tvTemperature.setText(temp + "°C");
        tvCondition.setText(condition);
        tvAdvice.setText(advice);
    }
}