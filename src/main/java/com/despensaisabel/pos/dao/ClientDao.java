package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.Client;

import java.util.List;

public interface ClientDao {

    List<Client> search(String searchText);

    List<Client> findAll();

    void save(Client client);

    void deleteById(int clientId);
}
