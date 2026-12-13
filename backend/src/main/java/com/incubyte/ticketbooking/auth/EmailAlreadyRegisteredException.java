package com.incubyte.ticketbooking.auth;

public class EmailAlreadyRegisteredException extends RuntimeException 
{

    public EmailAlreadyRegisteredException(String message) 
    {
        super(message);
    }
}