package com.github.axinger.oop;


import com.github.axinger.model.Person;

public class Student extends Person {
    public Student() {
    }

    public Student(String name, Integer age) {
        super(1, name, "man", age, "");
    }
}
