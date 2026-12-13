package com.team9.studentplacementportalbackend.api;

import java.util.List;

public record ApiError(boolean success, String message, String errorCode, List<String> errors) {
}
