package com.example.studentcounter;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

public class StudentsActivity extends AppCompatActivity {

    private FirebaseFirestore db;

    private LinearLayout studentContainer;
    private ProgressBar progressBar;
    private Button btnRefresh;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_students);

        db = FirebaseFirestore.getInstance();

        studentContainer = findViewById(R.id.studentContainer);
        progressBar = findViewById(R.id.progressBar);
        btnRefresh = findViewById(R.id.btnRefresh);

        btnRefresh.setOnClickListener(v -> loadStudents());

        loadStudents();
    }

    private void loadStudents() {

        studentContainer.removeAllViews();

        progressBar.setVisibility(View.VISIBLE);
        btnRefresh.setEnabled(false);

        db.collection("students")
                .orderBy("number", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    progressBar.setVisibility(View.GONE);
                    btnRefresh.setEnabled(true);

                    if (querySnapshot.isEmpty()) {
                        showMessage(
                                "No students found. Add your first student!"
                        );
                        return;
                    }

                    for (DocumentSnapshot document :
                            querySnapshot.getDocuments()) {

                        String id = document.getId();
                        String name = document.getString("name");
                        String section = document.getString("section");

                        addStudentCard(
                                id,
                                name == null ? "" : name,
                                section == null ? "" : section
                        );
                    }
                })
                .addOnFailureListener(e -> {

                    progressBar.setVisibility(View.GONE);
                    btnRefresh.setEnabled(true);

                    showMessage("Unable to load students.");

                    Toast.makeText(
                            StudentsActivity.this,
                            "Error: " + e.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void addStudentCard(
            String id,
            String name,
            String section) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18, 18, 18, 18);
        card.setBackgroundResource(
                R.drawable.input_background
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.bottomMargin = 14;
        card.setLayoutParams(params);

        TextView studentId = new TextView(this);
        studentId.setText(id);
        studentId.setTextColor(0xFF2563EB);
        studentId.setTextSize(14);
        studentId.setTypeface(
                null,
                android.graphics.Typeface.BOLD
        );

        TextView studentName = new TextView(this);
        studentName.setText(name);
        studentName.setTextColor(0xFF172B4D);
        studentName.setTextSize(19);
        studentName.setPadding(0, 8, 0, 5);
        studentName.setTypeface(
                null,
                android.graphics.Typeface.BOLD
        );

        TextView studentSection = new TextView(this);
        studentSection.setText("Section: " + section);
        studentSection.setTextColor(0xFF718096);
        studentSection.setTextSize(14);

        card.addView(studentId);
        card.addView(studentName);
        card.addView(studentSection);

        // Java animation: no anim folder required
        card.setAlpha(0f);
        card.setTranslationY(35f);

        card.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(450)
                .start();

        studentContainer.addView(card);
    }

    private void showMessage(String message) {

        TextView textView = new TextView(this);
        textView.setText(message);
        textView.setTextColor(0xFF718096);
        textView.setTextSize(15);
        textView.setGravity(Gravity.CENTER);
        textView.setPadding(15, 35, 15, 35);

        studentContainer.addView(textView);
    }
}
