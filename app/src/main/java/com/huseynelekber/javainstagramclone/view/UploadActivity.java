package com.huseynelekber.javainstagramclone.view;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.huseynelekber.javainstagramclone.databinding.ActivityUploadBinding;

import java.util.HashMap;
import java.util.Map;

public class UploadActivity extends AppCompatActivity {

    private FirebaseAuth auth;
    private FirebaseFirestore firebaseFirestore;
    private ActivityUploadBinding binding;
    ActivityResultLauncher<Intent> activityResultLauncher;
    ActivityResultLauncher<String> permissionLauncher;
    Uri imageData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUploadBinding.inflate(getLayoutInflater());
        View view = binding.getRoot();
        setContentView(view);
        registerLauncher();

        auth = FirebaseAuth.getInstance();
        firebaseFirestore = FirebaseFirestore.getInstance();

        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", "djgg9r6s"); // <-- BURAYA CLOUDINARY CLOUD NAME YAZIN
        config.put("secure", "true");

        try {
            MediaManager.init(this, config);
        } catch (Exception e) {
            // MediaManager artıq başladılıbsa təkrar xəta verməsin
        }
    }

    public void uploadButton(View view) {
        if (imageData != null) {
            MediaManager.get().upload(imageData)
                    .unsigned("instagram_upload") // <-- BURAYA CLOUDINARY UNSIGNED UPLOAD PRESET YAZIN
                    .callback(new UploadCallback() {
                        @Override
                        public void onStart(String requestId) {
                            Toast.makeText(UploadActivity.this, "Uploading...", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onProgress(String requestId, long bytes, long totalBytes) {
                        }

                        @Override
                        public void onSuccess(String requestId, Map resultData) {
                            String downloadUrl = (String) resultData.get("secure_url");
                            String comment = binding.commentText.getText().toString();

                            FirebaseUser user = auth.getCurrentUser();
                            String email = user != null ? user.getEmail() : "";

                            HashMap<String, Object> postData = new HashMap<>();
                            postData.put("downloadUrl", downloadUrl);
                            postData.put("comment", comment);
                            postData.put("email", email);
                            postData.put("date", FieldValue.serverTimestamp());

                            firebaseFirestore.collection("Post").add(postData).addOnSuccessListener(new OnSuccessListener<DocumentReference>() {
                                @Override
                                public void onSuccess(DocumentReference documentReference) {
                                    Intent intent = new Intent(UploadActivity.this, FeedActivity.class);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                                    startActivity(intent);
                                }
                            }).addOnFailureListener(new OnFailureListener() {
                                @Override
                                public void onFailure(@NonNull Exception e) {
                                    Toast.makeText(UploadActivity.this, e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
                                }
                            });
                        }

                        @Override
                        public void onError(String requestId, ErrorInfo error) {
                            Toast.makeText(UploadActivity.this, error.getDescription(), Toast.LENGTH_LONG).show();
                        }

                        @Override
                        public void onReschedule(String requestId, ErrorInfo error) {
                        }
                    }).dispatch();
        }
    }


    public void selectImage(View view){
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
            if (ContextCompat.checkSelfPermission(UploadActivity.this , Manifest.permission.READ_MEDIA_IMAGES)!= PackageManager.PERMISSION_GRANTED){
                if (ActivityCompat.shouldShowRequestPermissionRationale(UploadActivity.this ,Manifest.permission.READ_MEDIA_IMAGES)){
                    Snackbar.make(view , "Permission needed for the gallery." , Snackbar.LENGTH_INDEFINITE).setAction("Give permission. ", new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            //request permission
                            permissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES);
                        }
                    }).show();
                }else {
                    //request permission
                    permissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES);

                }
            }else {
                // go to gallery
                Intent intenttoGallrty = new Intent(Intent.ACTION_PICK , MediaStore.Images.Media.EXTERNAL_CONTENT_URI );
                activityResultLauncher.launch(intenttoGallrty);

            }

        }else{
            if (ContextCompat.checkSelfPermission(UploadActivity.this , Manifest.permission.READ_EXTERNAL_STORAGE)!= PackageManager.PERMISSION_GRANTED){
                if (ActivityCompat.shouldShowRequestPermissionRationale(UploadActivity.this ,Manifest.permission.READ_EXTERNAL_STORAGE)){
                    Snackbar.make(view , "Permission needed for the gallery." , Snackbar.LENGTH_INDEFINITE).setAction("Give permission. ", new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            //request permission
                            permissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
                        }
                    }).show();
                }else {
                    //request permission
                    permissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);

                }
            }else {
                // go to gallery
                Intent intenttoGallrty = new Intent(Intent.ACTION_PICK , MediaStore.Images.Media.EXTERNAL_CONTENT_URI );
                activityResultLauncher.launch(intenttoGallrty);

            }

        }

    }




    private void registerLauncher(){
        activityResultLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), new ActivityResultCallback<ActivityResult>() {
            @Override
            public void onActivityResult(ActivityResult result) {
                if (result.getResultCode() == RESULT_OK){
                    Intent resultIntent =  result.getData();
                    if (resultIntent != null){
                        imageData = resultIntent.getData();
                       binding.imageView.setImageURI(imageData);

                    }
                }
            }
        });
        permissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), new ActivityResultCallback<Boolean>() {
            @Override
            public void onActivityResult(Boolean result) {
                if (result){
                    //go to gallaery
                    Intent intenttoGallrty = new Intent(Intent.ACTION_PICK , MediaStore.Images.Media.EXTERNAL_CONTENT_URI );
                    activityResultLauncher.launch(intenttoGallrty);

                }else {
                    // permission denied
                    Toast.makeText(UploadActivity.this , "Permission needed", Toast.LENGTH_LONG ).show();
                }
            }
        });
    }
}