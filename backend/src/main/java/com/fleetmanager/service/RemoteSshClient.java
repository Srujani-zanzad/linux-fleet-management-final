package com.fleetmanager.service;

public interface RemoteSshClient extends AutoCloseable {

    boolean connect(String host, int port, String username, String password, String privateKey);

    String execute(String command);

    boolean uploadDirectory(String localDirectory, String remoteDirectory);

    boolean writeRemoteFile(String remotePath, String content);

    void close();
}
