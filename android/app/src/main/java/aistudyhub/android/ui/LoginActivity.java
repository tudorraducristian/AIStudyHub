package aistudyhub.android.ui;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.TextInputLayout;

import aistudyhub.android.App;
import aistudyhub.android.R;
import aistudyhub.android.data.Session;
import aistudyhub.android.net.ApiCallback;
import aistudyhub.android.net.ServerAddress;
import aistudyhub.android.net.dto.LoginRequest;
import aistudyhub.android.net.dto.LoginResponse;

/**
 * Prima "camera" a aplicatiei. Daca telefonul tine minte un token, trecem direct mai departe.
 * Altfel omul scrie adresa laptopului, emailul si parola.
 */
public class LoginActivity extends AppCompatActivity {

    /** Android 17 (API 37): legatura cu o adresa din reteaua locala cere permisiunea asta, ceruta la rulare. */
    private static final String LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK";
    private static final int ANDROID_17 = 37;

    /** Fereastra "Permiti accesul la dispozitivele din apropiere?"; la "da", login-ul pleaca. */
    private final ActivityResultLauncher<String> askLocalNetwork =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    login();
                } else {
                    Toast.makeText(this, R.string.local_network_denied, Toast.LENGTH_LONG).show();
                }
            });

    private TextInputLayout serverLayout;
    private EditText serverInput;
    private EditText emailInput;
    private EditText passwordInput;
    private Button loginButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Session session = App.get(this).session();
        if (session.hasToken()) {
            openCourses();
            return;
        }

        setContentView(R.layout.activity_login);
        setSupportActionBar(findViewById(R.id.toolbar));
        serverLayout = findViewById(R.id.serverLayout);
        serverInput = findViewById(R.id.serverInput);
        emailInput = findViewById(R.id.emailInput);
        passwordInput = findViewById(R.id.passwordInput);
        loginButton = findViewById(R.id.loginButton);

        serverInput.setText(session.getServerAddress());
        loginButton.setOnClickListener(v -> login());
    }

    private void login() {
        // Adresa se verifica aici, pe telefon, inainte sa plece vreo cerere.
        ServerAddress address;
        try {
            address = ServerAddress.parse(serverInput.getText().toString());
        } catch (IllegalArgumentException e) {
            serverLayout.setError(getString(R.string.invalid_server));
            return;
        }
        serverLayout.setError(null);

        // localhost (prin cablu, cu adb reverse) nu e retea locala; hotspot-ul si Wi-Fi-ul sint.
        if (needsLocalNetworkPermission(address)) {
            askLocalNetwork.launch(LOCAL_NETWORK);
            return;
        }

        App app = App.get(this);
        String server = address.display();
        if (!server.equals(app.session().getServerAddress())) {
            // Alt server: curierul vechi stie drumul vechi, deci facem unul nou.
            app.session().setServerAddress(server);
            app.resetApi();
        }

        LoginRequest request = new LoginRequest(
                emailInput.getText().toString().trim(),
                passwordInput.getText().toString());

        // Butonul ramane oprit cat e curierul pe drum, ca sa nu plece doua cereri.
        loginButton.setEnabled(false);
        app.api().login(request).enqueue(new ApiCallback<LoginResponse>(this) {
            @Override
            protected void onSuccess(LoginResponse body) {
                app.session().save(server, body.token, body.displayName);
                app.liveSocket().connect();
                openCourses();
            }

            @Override
            protected void onDone() {
                loginButton.setEnabled(true);
            }
        });
    }

    private boolean needsLocalNetworkPermission(ServerAddress address) {
        String host = address.display().substring(0, address.display().lastIndexOf(':'));
        boolean loopback = host.equals("localhost") || host.startsWith("127.");
        return Build.VERSION.SDK_INT >= ANDROID_17 && !loopback
                && ContextCompat.checkSelfPermission(this, LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED;
    }

    private void openCourses() {
        startActivity(new Intent(this, CoursesActivity.class));
        finish();
    }
}
