package com.incubyte.ticketbooking.auth;

public class InvalidCredentialsException extends RuntimeException 
{

    public InvalidCredentialsException(String message) 
    {
        super(message);
    }
}