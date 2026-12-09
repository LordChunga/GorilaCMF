package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.Client;

import java.util.List;
import java.util.Optional;

public interface ClientDao {

    List<Client> search(String searchText);

    List<Client> findAll();

    Optional<Client> findByCuit(String cuit);

    int saveAndReturnId(Client client);

    void save(Client client);

    void deleteById(int clientId);
}
