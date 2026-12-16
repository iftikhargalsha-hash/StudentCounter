package com.example.studentcounter;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private EditText etName, etSection;
    private Button btnSave, btnView;
    private TextView tvTotalStudents;
    private LinearLayout recentStudentsContainer;

    private FirebaseFirestore db;
    private ListenerRegistration counterListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();

        etName = findViewById(R.id.etName);
        etSection = findViewById(R.id.etSection);
        btnSave = findViewById(R.id.btnSave);
        btnView = findViewById(R.id.btnView);
        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        recentStudentsContainer =
                findViewById(R.id.recentStudentsContainer);

        // Dashboard animation
        View totalCard = findViewById(R.id.totalCard);
        totalCard.setAlpha(0f);
        totalCard.setTranslationY(35f);
        totalCard.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(700)
                .start();

        btnSave.setOnClickListener(v -> saveStudent());

        btnView.setOnClickListener(v -> {
            startActivity(new Intent(
                    MainActivity.this,
                    StudentsActivity.class
            ));
        });

        listenToTotalStudents();
        loadRecentStudents();
    }

    private void saveStudent() {

        String name = etName.getText().toString().trim();
        String section = etSection.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError("Please enter student name");
            etName.requestFocus();
            return;
        }

        if (section.isEmpty()) {
            etSection.setError("Please enter section");
            etSection.requestFocus();
            return;
        }

        btnSave.setEnabled(false);
        btnSave.setText("Saving Student...");

        DocumentReference counterRef =
                db.collection("counters")
                        .document("studentCounter");

        db.runTransaction(transaction -> {

            DocumentSnapshot counterSnapshot =
                    transaction.get(counterRef);

            long lastNumber = 0;

            if (counterSnapshot.exists()) {
                Long savedNumber =
                        counterSnapshot.getLong("lastNumber");

                if (savedNumber != null) {
                    lastNumber = savedNumber;
                }
            }

            long nextNumber = lastNumber + 1;

            String studentId = String.format(
                    Locale.US,
                    "Student-%02d",
                    nextNumber
            );

            DocumentReference studentRef =
                    db.collection("students")
                            .document(studentId);

            DocumentSnapshot existingStudent =
                    transaction.get(studentRef);

            if (existingStudent.exists()) {
                throw new IllegalStateException(
                        "Student ID already exists: " + studentId
                );
            }

            Map<String, Object> student = new HashMap<>();
            student.put("name", name);
            student.put("section", section);
            student.put("number", nextNumber);

            Map<String, Object> counter = new HashMap<>();
            counter.put("lastNumber", nextNumber);

            transaction.set(studentRef, student);
            transaction.set(counterRef, counter);

            return studentId;

        }).addOnSuccessListener(studentId -> {

            btnSave.setEnabled(true);
            btnSave.setText("＋  Save Student");

            etName.setText("");
            etSection.setText("");

            Toast.makeText(
                    MainActivity.this,
                    studentId + " saved successfully!",
                    Toast.LENGTH_LONG
            ).show();

            loadRecentStudents();

        }).addOnFailureListener(e -> {

            btnSave.setEnabled(true);
            btnSave.setText("＋  Save Student");

            Toast.makeText(
                    MainActivity.this,
                    "Save failed: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        });
    }

    private void listenToTotalStudents() {

        DocumentReference counterRef =
                db.collection("counters")
                        .document("studentCounter");

        counterListener = counterRef.addSnapshotListener(
                (snapshot, error) -> {

                    if (error != null) {
                        Toast.makeText(
                                MainActivity.this,
                                "Could not load student total",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    if (snapshot != null && snapshot.exists()) {

                        Long total = snapshot.getLong("lastNumber");

                        tvTotalStudents.setText(
                                String.valueOf(
                                        total == null ? 0 : total
                                )
                        );

                    } else {
                        tvTotalStudents.setText("0");
                    }
                }
        );
    }

    private void loadRecentStudents() {

        recentStudentsContainer.removeAllViews();

        db.collection("students")
                .orderBy("number", Query.Direction.DESCENDING)
                .limit(3)
                .get()
                .addOnSuccessListener(querySnapshot -> {

                    if (querySnapshot.isEmpty()) {
                        TextView empty = new TextView(this);
                        empty.setText("No students registered yet.");
                        empty.setTextColor(0xFF718096);
                        empty.setTextSize(14);
                        empty.setPadding(4, 15, 4, 15);

                        recentStudentsContainer.addView(empty);
                        return;
                    }

                    for (DocumentSnapshot document :
                            querySnapshot.getDocuments()) {

                        String id = document.getId();
                        String name = document.getString("name");
                        String section = document.getString("section");

                        addRecentStudentCard(
                                id,
                                name == null ? "" : name,
                                section == null ? "" : section
                        );
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                MainActivity.this,
                                "Could not load recent students: "
                                        + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show()
                );
    }

    private void addRecentStudentCard(
            String id,
            String name,
            String section) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(16, 15, 16, 15);
        card.setBackgroundResource(
                R.drawable.input_background
        );

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.bottomMargin = 12;
        card.setLayoutParams(cardParams);

        TextView icon = new TextView(this);
        icon.setText("👤");
        icon.setTextSize(23);
        card.addView(icon);

        LinearLayout details = new LinearLayout(this);
        details.setOrientation(LinearLayout.VERTICAL);
        details.setPadding(14, 0, 0, 0);

        TextView studentName = new TextView(this);
        studentName.setText(name);
        studentName.setTextColor(0xFF172B4D);
        studentName.setTextSize(16);
        studentName.setTypeface(
                null,
                android.graphics.Typeface.BOLD
        );

        TextView studentInfo = new TextView(this);
        studentInfo.setText(
                id + "  •  Section " + section
        );
        studentInfo.setTextColor(0xFF718096);
        studentInfo.setTextSize(12);

        details.addView(studentName);
        details.addView(studentInfo);
        card.addView(details);

        // Smooth slide-up animation
        card.setAlpha(0f);
        card.setTranslationY(35f);

        card.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(450)
                .start();

        recentStudentsContainer.addView(card);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (counterListener != null) {
            counterListener.remove();
        }
    }
}
