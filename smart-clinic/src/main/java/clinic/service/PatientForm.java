package clinic.service;

import clinic.model.Gender;

public record PatientForm(String name, int age, Gender gender, String phone, String address, String bloodGroup) { }
