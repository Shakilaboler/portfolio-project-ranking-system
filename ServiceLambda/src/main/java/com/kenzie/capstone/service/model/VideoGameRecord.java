package com.kenzie.capstone.service.model;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBAttribute;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBHashKey;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBTable;

import java.util.Objects;
import java.util.Set;

/**
 * One row of the VideoGames DynamoDB table.
 */
@DynamoDBTable(tableName = "VideoGames")
public class VideoGameRecord {
    private String name;
    private String description;
    private Set<String> consoles;
    private int upwardVote;
    private int downwardVote;
    private int totalVote;
    private String image;

    @DynamoDBHashKey(attributeName = "name")
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @DynamoDBAttribute(attributeName = "Description")
    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @DynamoDBAttribute(attributeName = "Consoles")
    public Set<String> getConsoles() {
        return consoles;
    }

    public void setConsoles(Set<String> consoles) {
        this.consoles = consoles;
    }

    @DynamoDBAttribute(attributeName = "UpwardVote")
    public int getUpwardVote() {
        return upwardVote;
    }

    public void setUpwardVote(int upwardVote) {
        this.upwardVote = upwardVote;
    }

    @DynamoDBAttribute(attributeName = "DownwardVote")
    public int getDownwardVote() {
        return downwardVote;
    }

    public void setDownwardVote(int downwardVote) {
        this.downwardVote = downwardVote;
    }

    @DynamoDBAttribute(attributeName = "TotalVote")
    public int getTotalVote() {
        return totalVote;
    }

    public void setTotalVote(int totalVote) {
        this.totalVote = totalVote;
    }

    @DynamoDBAttribute(attributeName = "Image")
    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof VideoGameRecord that)) {
            return false;
        }
        return upwardVote == that.upwardVote
                && downwardVote == that.downwardVote
                && totalVote == that.totalVote
                && Objects.equals(name, that.name)
                && Objects.equals(description, that.description)
                && Objects.equals(image, that.image)
                && Objects.equals(consoles, that.consoles);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, description, image, consoles, upwardVote, downwardVote, totalVote);
    }

    @Override
    public String toString() {
        return "VideoGameRecord{name='" + name + "', upwardVote=" + upwardVote
                + ", downwardVote=" + downwardVote + ", totalVote=" + totalVote + "}";
    }
}
