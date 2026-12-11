package com.timepass.url_shortner.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.data.mongodb.repository.Update;
import org.springframework.stereotype.Repository;

import com.timepass.url_shortner.model.Url;


@Repository 
public interface UrlRepository extends MongoRepository<Url , String>{

    @Query("{ '_id' : ?0 }")
    @Update ("{ '$inc' : {count : 1 } }")
    void incrementCount(String urlCode);

    @Query("{ '_id' : ?0 }")
    @Update ("{ '$inc' : {count : ?1 } }")
    int incrementCount(String urlCode , int count);
}