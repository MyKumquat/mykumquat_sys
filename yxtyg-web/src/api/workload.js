import request from '@/utils/request'

/**
 * 工作量核定相关API
 */

// 分页查询工作量核定需求
export function getWorkloadList(params) {
  return request({
    url: '/workload/list',
    method: 'get',
    params
  })
}

// 获取工作量核定需求详情
export function getWorkloadDetail(id) {
  return request({
    url: `/workload/detail/${id}`,
    method: 'get'
  })
}

// 新增工作量核定需求
export function addWorkload(data) {
  return request({
    url: '/workload/add',
    method: 'post',
    data
  })
}

// 更新工作量核定需求
export function updateWorkload(data) {
  return request({
    url: '/workload/update',
    method: 'put',
    data
  })
}

// 填写最终核定工作量
export function fillFinalWorkload(data) {
  return request({
    url: '/workload/final-workload',
    method: 'put',
    data
  })
}

// 删除工作量核定需求
export function deleteWorkload(id) {
  return request({
    url: `/workload/delete/${id}`,
    method: 'delete'
  })
}
