package com.example.myapplication;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import EntityClass.Patient;

public class MyPatientsAdapter extends RecyclerView.Adapter<MyPatientsAdapter.PatientViewHolder> {
    private List<Patient> patientList;
    private OnPatientClickListener listener;

    public interface OnPatientClickListener {
        void onPatientClick(Patient patient);
    }

    public MyPatientsAdapter(List<Patient> patientList) {
        this.patientList = patientList;
    }

    public void setOnPatientClickListener(OnPatientClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_patient, parent, false);
        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        Patient patient = patientList.get(position);
        holder.bind(patient);
    }

    @Override
    public int getItemCount() {
        return patientList.size();
    }

    class PatientViewHolder extends RecyclerView.ViewHolder {
        private TextView tvPatientId;
        private TextView tvPatientName;
        private TextView tvGender;
        private TextView tvAge;
        private TextView tvPhone;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPatientId = itemView.findViewById(R.id.tv_patient_id);
            tvPatientName = itemView.findViewById(R.id.tv_patient_name);
            tvGender = itemView.findViewById(R.id.tv_gender);
            tvAge = itemView.findViewById(R.id.tv_age);
            tvPhone = itemView.findViewById(R.id.tv_phone);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onPatientClick(patientList.get(position));
                }
            });
        }

        public void bind(Patient patient) {
            tvPatientId.setText(String.valueOf(patient.getPatientId()));
            tvPatientName.setText(patient.getPatientName());
            tvGender.setText(patient.getGender());
            tvAge.setText(String.valueOf(patient.getAge()));
            tvPhone.setText(patient.getPhone());
        }
    }
} 