package com.productservice.dto;


import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor 
public class ResponseStatus {

	 private final int code;
	    private final String name;
	    
	
	 public static final ResponseStatus SUCCESS = new ResponseStatus(200, "SUCCESS");
	    public static final ResponseStatus UNAUTHORIZED = new ResponseStatus(401, "UNAUTHORIZED");
	    public static final ResponseStatus TOO_MANY_REQUESTS = new ResponseStatus(429, "TOO_MANY_REQUESTS");
	    public static final ResponseStatus CREATED = new ResponseStatus(201, "CREATED");
	    public static final ResponseStatus BAD_REQUEST = new ResponseStatus(400, "BAD_REQUEST");
	    public static final ResponseStatus FORBIDDEN = new ResponseStatus(403, "FORBIDDEN");
	    public static final ResponseStatus NOT_FOUND = new ResponseStatus(404, "NOT_FOUND");
	    public static final ResponseStatus SERVER_ERROR = new ResponseStatus(500, "SERVER_ERROR");
	    public static final ResponseStatus CONFLICT       = new ResponseStatus(409, "CONFLICT"); // e.g. email already exists

	    
	    @Override
	    public String toString() { return name + "(" + code + ")"; }
}

