package com.shopping.controller.dto;

public record ApiError(int status, String error, String message) {
}
