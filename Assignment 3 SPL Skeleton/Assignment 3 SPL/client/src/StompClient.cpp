
#include "../include/ConnectionHandler.h"
#include <iostream>
#include <sstream>
#include <string>

int main(int argc, char *argv[]) {
    std::string line;
    std::cout << "Client started. Type: login host:port user pass\n";

    while (std::getline(std::cin, line)) {
    std::cout << "RAW: [" << line << "]\n";

    std::istringstream iss(line);
    std::string cmd;
    iss >> cmd;

    std::cout << "CMD: [" << cmd << "]\n";

    if (cmd == "login") {
    std::string hostPort, user, pass;
    iss >> hostPort >> user >> pass;

    if (hostPort.empty() || user.empty() || pass.empty()) {
        std::cout << "Usage: login host:port user pass\n";
        continue;
    }

    auto pos = hostPort.find(':');
    if (pos == std::string::npos) {
        std::cout << "Usage: login host:port user pass\n";
        continue;
    }

    std::string host = hostPort.substr(0, pos);
    short port = (short)std::stoi(hostPort.substr(pos + 1));
	std::cout << "host=[" << host << "], port=[" << port << "]\n";

    ConnectionHandler handler(host, port);

    if (!handler.connect()) {
        std::cout << "Cannot connect to " << host << ":" << port << "\n";
        continue;
    }

    std::cout << "TCP connected to " << host << ":" << port << "\n";

    break; // זמני – נעצור כאן אחרי הצלחה
}

}

    return 0;
}
