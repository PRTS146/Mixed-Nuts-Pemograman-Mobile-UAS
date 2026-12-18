package com.miplant.mobile.network;

public interface ServiceCallback<T> {
    void onSuccess(T data);
    void onError(String message);
}