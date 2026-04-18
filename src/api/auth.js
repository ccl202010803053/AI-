import http from "./http";

/**
 * 登录API函数
 * @param {Object} payload - 登录请求的参数对象
 * @returns {Promise} 返回一个Promise对象，包含登录请求的结果
 */
export const loginApi = (payload) => http.post("/api/auth/login", payload);
/**
 * 获取用户个人资料信息的API函数
 * 该函数通过HTTP GET请求获取当前登录用户的个人资料信息
 * @returns {Promise} 返回一个Promise对象，包含服务器响应的用户个人资料数据
 */
export const getProfileApi = () => http.get("/api/auth/me");
/**
 * 更新用户个人资料的API函数
 * @param {Object} payload - 包含用户个人资料更新数据的对象
 * @returns {Promise} - 返回一个Promise对象，包含API请求的结果
 */
export const updateProfileApi = (payload) =>
  http.put("/api/auth/profile", payload);
