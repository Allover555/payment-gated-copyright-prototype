// SPDX-License-Identifier: MIT
pragma solidity ^0.4.25;
pragma experimental ABIEncoderV2;

/// @title 版权存证合约
/// @notice 用于作品版权注册、查询
/// @dev v2: 引入 operator 权限分层（owner 治理 / operator 记账），事件增加 indexed 主题便于链上过滤
contract CopyrightRegistry {

    address public owner;

    // 运营方授权的记账账户（如后端服务账户），owner 可增删
    mapping(address => bool) public operators;

    modifier onlyOwner() {
        require(msg.sender == owner, "Only owner can call this function");
        _;
    }

    modifier onlyOperator() {
        require(msg.sender == owner || operators[msg.sender], "Caller is not an authorized operator");
        _;
    }

    constructor() public {
        owner = msg.sender;
    }

    // ======================== 权限治理 ========================

    event OperatorGranted(address indexed operator);
    event OperatorRevoked(address indexed operator);

    /// @notice 授权记账账户
    function grantOperator(address _operator) public onlyOwner {
        require(_operator != address(0), "Operator cannot be zero address");
        operators[_operator] = true;
        emit OperatorGranted(_operator);
    }

    /// @notice 吊销记账账户
    function revokeOperator(address _operator) public onlyOwner {
        operators[_operator] = false;
        emit OperatorRevoked(_operator);
    }

    /// @notice 查询某地址是否具备记账权限
    function isOperator(address _addr) public view returns (bool) {
        return _addr == owner || operators[_addr];
    }

    // ======================== 版权存证 ========================

    struct Copyright {
        string  fileHash;       // 文件SHA-256哈希
        string  authorDid;      // 作者WeIdentity DID
        string  ipfsCid;        // IPFS CID
        string  title;          // 作品标题
        uint8   workType;       // 1-图片 2-音频 3-视频
        uint256 timestamp;      // 存证时间戳
        bool    exists;
    }

    // fileHash => Copyright
    mapping(string => Copyright) private copyrights;
    // 版权ID列表
    string[] private hashList;

    // fileHashKey = keccak256(fileHash)，作为 indexed 主题支持按作品过滤事件；
    // 字符串本体保留在 data 区，保证 WeBASE 浏览器可读
    event CopyrightRegistered(bytes32 indexed fileHashKey, string fileHash, string authorDid, string ipfsCid, uint256 timestamp);

    /// @notice 注册版权
    function register(
        string memory _fileHash,
        string memory _authorDid,
        string memory _ipfsCid,
        string memory _title,
        uint8 _workType
    ) public onlyOperator {
        require(!copyrights[_fileHash].exists, "Copyright already registered");
        require(bytes(_fileHash).length > 0, "File hash cannot be empty");
        require(bytes(_authorDid).length > 0, "Author DID cannot be empty");

        copyrights[_fileHash] = Copyright({
            fileHash:  _fileHash,
            authorDid: _authorDid,
            ipfsCid:   _ipfsCid,
            title:     _title,
            workType:  _workType,
            timestamp: block.timestamp,
            exists:    true
        });
        hashList.push(_fileHash);

        emit CopyrightRegistered(keccak256(abi.encodePacked(_fileHash)), _fileHash, _authorDid, _ipfsCid, block.timestamp);
    }

    /// @notice 根据文件哈希查询版权
    function query(string memory _fileHash) public view
        returns (string memory, string memory, string memory, string memory, uint8, uint256)
    {
        require(copyrights[_fileHash].exists, "Copyright not found");
        Copyright storage c = copyrights[_fileHash];
        return (c.fileHash, c.authorDid, c.ipfsCid, c.title, c.workType, c.timestamp);
    }

    /// @notice 检查版权是否已注册
    function isRegistered(string memory _fileHash) public view returns (bool) {
        return copyrights[_fileHash].exists;
    }

    /// @notice 获取总注册数
    function getCount() public view returns (uint256) {
        return hashList.length;
    }
}
