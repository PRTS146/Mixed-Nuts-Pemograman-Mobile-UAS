package com.miplant.mobile.model;

import java.util.Arrays;
import java.util.List;

public final class LegalContent {
    public static class Section {
        public final String heading, body;
        public Section(String h, String b) { this.heading = h; this.body = b; }
    }

    public static final List<Section> PRIVACY_SECTIONS = Arrays.asList(
            new Section("1. Introduction", "Welcome to MiPlant.\n\nMiPlant is a smart plant care application designed to help users monitor, manage, and maintain their plants through an integrated digital platform. This Privacy Policy explains how MiPlant collects, uses, stores, processes, and protects your information."),
            new Section("2. Information We Collect", "• Personal & Account Info: Display name, email address, authentication info, and profile preferences.\n• Plant & Garden Info: Plant names, categories, watering schedules, and growth records.\n• Device & Sensor Info: Device code, soil moisture, air humidity, temperature, plant height, and online status.\n• Network & Activity Info: Wi-Fi SSID during pairing, watering logs, alerts, and notification preferences."),
            new Section("3. How We Use Your Information", "• Account, Plant & Device Management\n• Environmental Monitoring & Smart Watering\n• Activity Tracking, Notifications & Security"),
            new Section("4. Information Sharing & Security", "MiPlant does not sell users' personal information. Data is only processed by cloud, authentication, and weather services required to operate MiPlant, protected with reasonable technical safeguards."),
            new Section("5. Your Privacy Rights", "You have the right to access, correct, delete, or withdraw consent regarding your personal information at any time."),
            new Section("6. Contact Us", "Application: MiPlant\nApplication Owner: MixedNuts Studio\nEmail: mixednutsstudio@gmail.com\nAddress: Baloi-Sei Ladi, Jl. Gajah Mada, Tiban Indah, Kec. Sekupang, Kota Batam, Kepulauan Riau 29426\nCountry: Indonesia")
    );

    public static final List<Section> TERMS_SECTIONS = Arrays.asList(
            new Section("1. Acceptance of Terms", "Welcome to MiPlant, operated by MixedNuts Studio. By creating an account, connecting a compatible device, or using MiPlant, you agree to these Terms & Conditions and our Privacy Policy."),
            new Section("2. Accounts & Security", "• Provide accurate account information and keep your credentials confidential.\n• You are responsible for device configurations and watering commands issued from your account."),
            new Section("3. Connected Devices & Automated Watering", "• Sensor readings and watering commands depend on hardware calibration, power, and Wi-Fi connectivity.\n• MiPlant provides decision-support tools and cannot guarantee plant survival or uninterrupted hardware operation."),
            new Section("4. Acceptable Use & Intellectual Property", "Use MiPlant only for lawful plant care purposes. All interface design, graphics, and software belong to MixedNuts Studio."),
            new Section("5. Disclaimers & Governing Law", "MiPlant is provided on an 'as is' basis and governed by the laws of the Republic of Indonesia."),
            new Section("6. Contact Us", "Application: MiPlant\nApplication Owner: MixedNuts Studio\nEmail: mixednutsstudio@gmail.com\nAddress: Baloi-Sei Ladi, Jl. Gajah Mada, Tiban Indah, Kec. Sekupang, Kota Batam, Kepulauan Riau 29426\nCountry: Indonesia")
    );

    private LegalContent() {}
}