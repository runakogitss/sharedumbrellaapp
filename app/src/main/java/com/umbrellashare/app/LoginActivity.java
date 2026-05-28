package com.umbrellashare.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etUsername, etPassword;
    private android.view.View progressBar;
    private final OkHttpClient client = new OkHttpClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check if already logged in
        SharedPreferences prefs = getSharedPreferences("UmbrellaPrefs", MODE_PRIVATE);
        if (prefs.getBoolean("isLoggedIn", false)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        progressBar = findViewById(R.id.progressBar);
        Button btnLogin = findViewById(R.id.btnLogin);
        Button btnGoToRegister = findViewById(R.id.btnGoToRegister);

        btnLogin.setOnClickListener(v -> {
            String user = etUsername.getText() != null ? etUsername.getText().toString().trim() : "";
            String pass = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            } else {
                progressBar.setVisibility(android.view.View.VISIBLE);
                btnLogin.setEnabled(false);
                performLogin(user, pass);
            }
        });

        btnGoToRegister.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
        });


    }



    private void performLogin(String username, String password) {
        // First check dummy test case (Always allowed for Group 18 demo)
        if (username.equals("runakoreynard") && password.equals("dbmsmustGETA")) {
            saveLoginAndContinue(username);
            return;
        }

        // Updated: Using "identity" parameter key to match the updated Eclipse controller
        RequestBody formBody = new FormBody.Builder()
                .add("identity", username)
                .add("password", password)
                .build();

        Request request = new Request.Builder()
                .url(NetworkConfig.LOGIN_URL)
                .post(formBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(android.view.View.GONE);
                    findViewById(R.id.btnLogin).setEnabled(true);
                    Toast.makeText(LoginActivity.this, "Backend Offline. Please check Eclipse server.", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        String serverResponse = response.body().string().trim();

                        // If server returns a single word/username, it's a success.
                        // If it contains "Incorrect" or "not found", it's a failure.
                        if (!serverResponse.contains(" ") && !serverResponse.toLowerCase().contains("error") && !serverResponse.toLowerCase().contains("incorrect")) {
                            runOnUiThread(() -> saveLoginAndContinue(serverResponse));
                        } else if (serverResponse.equals("Login successful!")) {
                            // Fallback for old version of server
                            runOnUiThread(() -> saveLoginAndContinue(username));
                        } else {
                            runOnUiThread(() -> {
                                progressBar.setVisibility(android.view.View.GONE);
                                findViewById(R.id.btnLogin).setEnabled(true);
                                Toast.makeText(LoginActivity.this, serverResponse, Toast.LENGTH_LONG).show();
                            });
                        }
                    } else {
                        runOnUiThread(() -> {
                            progressBar.setVisibility(android.view.View.GONE);
                            findViewById(R.id.btnLogin).setEnabled(true);
                            Toast.makeText(LoginActivity.this, "Server Connection Error: " + response.code(), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
            }
        });
    }

    private void saveLoginAndContinue(String username) {
        // Fetch full profile data before continuing
        Request request = new Request.Builder()
                .url(NetworkConfig.PROFILE_URL + "?username=" + username)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                // Fallback to username if profile fetch fails
                completeLogin(username, username, "", "0.00", 100);
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    if (response.isSuccessful() && response.body() != null) {
                        String rawJson = response.body().string();
                        JSONObject obj = new JSONObject(rawJson);

                        String fullName = obj.optString("name", "");
                        if (fullName.isEmpty()) fullName = obj.optString("fullName", username);

                        String phone = obj.optString("phone", "");
                        if (phone.isEmpty()) phone = obj.optString("phoneNumber", "");
                        if (phone.isEmpty()) phone = obj.optString("mobile", "");

                        String balance = obj.optString("balance", "15.00"); // Default 15.00 as per Workbench
                        int creditScore = obj.optInt("credit_score", 100);

                        completeLogin(username, fullName, phone, balance, creditScore);
                    } else {
                        completeLogin(username, username, "", "15.00", 100);
                    }
                } catch (Exception e) {
                    completeLogin(username, username, "", "15.00", 100);
                }
            }
        });
    }

    private void completeLogin(String username, String fullName, String phone, String balance, int creditScore) {
        runOnUiThread(() -> {
            SharedPreferences.Editor editor = getSharedPreferences("UmbrellaPrefs", MODE_PRIVATE).edit();
            editor.putBoolean("isLoggedIn", true);
            editor.putString("username", username);
            editor.putString("fullName", fullName);
            editor.putString("phone", phone);
            editor.putString("balance", balance);
            editor.putInt("creditScore", creditScore);
            
            // RESET rental state for new session unless it's a known active user (Demo logic)
            // In a real app, this would be fetched from the backend.
            editor.putBoolean("isRenting", false); 

            editor.apply();

            Toast.makeText(this, "Welcome, " + fullName + "!", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}