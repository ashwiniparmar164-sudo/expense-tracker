package com.expensetracker.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

/**
 * Renders friendly error pages for the Thymeleaf controllers.
 * Unknown URLs (no matching controller) are handled by Spring Boot's error
 * controller, which picks templates/error/404.html automatically.
 */
@ControllerAdvice(basePackages = "com.expensetracker.controller.web")
public class WebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(WebExceptionHandler.class);

    @ExceptionHandler({ResourceNotFoundException.class, MethodArgumentTypeMismatchException.class})
    public ModelAndView handleNotFound(Exception ex, HttpServletRequest request, HttpServletResponse response) {
        log.debug("Not found on {}: {}", request.getRequestURI(), ex.getMessage());
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        ModelAndView mav = new ModelAndView("error/404");
        mav.addObject("path", request.getRequestURI());
        return mav;
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleUnexpected(Exception ex, HttpServletRequest request, HttpServletResponse response) {
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        return new ModelAndView("error/500");
    }
}
